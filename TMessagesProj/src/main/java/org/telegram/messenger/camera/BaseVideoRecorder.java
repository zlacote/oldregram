package org.telegram.messenger.camera;

import android.graphics.SurfaceTexture;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.AudioTimestamp;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaRecorder;
import android.opengl.EGL14;
import android.opengl.EGLExt;
import android.opengl.GLES20;
import android.opengl.GLUtils;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.Surface;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.video.MP4Builder;
import org.telegram.messenger.video.Mp4Movie;
import org.telegram.ui.Components.InstantCameraView;

import java.io.File;
import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.concurrent.ArrayBlockingQueue;

/**
 * Common video/audio encoder pipeline used by both CameraView (Camera1)
 * and InstantCameraView (round video messages, Camera1/CameraX).
 */
public abstract class BaseVideoRecorder implements Runnable {

    private static final String VIDEO_MIME_TYPE = "video/avc";
    private static final String AUDIO_MIME_TYPE = "audio/mp4a-latm";
    private static final int FRAME_RATE = 30;
    private static final int IFRAME_INTERVAL = 1;

    private static final int MSG_START_RECORDING = 0;
    private static final int MSG_STOP_RECORDING = 1;
    private static final int MSG_VIDEOFRAME_AVAILABLE = 2;
    private static final int MSG_AUDIOFRAME_AVAILABLE = 3;

    protected File videoFile;
    protected int videoWidth;
    protected int videoHeight;
    protected int videoBitrate;
    protected boolean videoConvertFirstWrite = true;
    protected boolean blendEnabled;

    protected Surface surface;
    protected android.opengl.EGLDisplay eglDisplay = EGL14.EGL_NO_DISPLAY;
    protected android.opengl.EGLContext eglContext = EGL14.EGL_NO_CONTEXT;
    protected android.opengl.EGLContext sharedEglContext;
    protected android.opengl.EGLConfig eglConfig;
    protected android.opengl.EGLSurface eglSurface = EGL14.EGL_NO_SURFACE;

    protected MediaCodec videoEncoder;
    protected MediaCodec audioEncoder;

    protected int prependHeaderSize;
    protected boolean firstEncode;

    protected MediaCodec.BufferInfo videoBufferInfo;
    protected MediaCodec.BufferInfo audioBufferInfo;
    protected MP4Builder mediaMuxer;
    protected ArrayList<InstantCameraView.AudioBufferInfo> buffersToWrite = new ArrayList<>();
    protected int videoTrackIndex = -5;
    protected int audioTrackIndex = -5;

    protected long lastCommitedFrameTime;
    protected long audioStartTime = -1;

    protected long currentTimestamp = 0;
    protected long lastTimestamp = -1;

    protected volatile EncoderHandler handler;

    protected final Object sync = new Object();
    protected boolean ready;
    protected volatile boolean running;
    protected volatile int sendWhenDone;
    protected long skippedTime;
    protected boolean skippedFirst;

    protected long desyncTime;
    protected long videoFirst = -1;
    protected long videoLast;
    protected long audioFirst = -1;
    protected boolean audioStopedByTime;

    protected int drawProgram;
    protected int vertexMatrixHandle;
    protected int textureMatrixHandle;
    protected int positionHandle;
    protected int textureHandle;
    protected int zeroTimeStamps;
    protected Integer lastCameraId = 0;

    protected AudioRecord audioRecorder;
    protected ArrayBlockingQueue<InstantCameraView.AudioBufferInfo> buffers = new ArrayBlockingQueue<>(10);

    protected final Runnable recorderRunnable = new Runnable() {

        @Override
        public void run() {
            long audioPresentationTimeUs = -1;
            int readResult;
            boolean done = false;
            boolean shouldUseTimestamp = useAudioTimestamp();
            AudioTimestamp audioTimestamp = shouldUseTimestamp ? new AudioTimestamp() : null;
            int sampleRate = getAudioSampleRate();
            while (!done) {
                if (!running && audioRecorder.getRecordingState() != AudioRecord.RECORDSTATE_STOPPED) {
                    try {
                        audioRecorder.stop();
                    } catch (Exception e) {
                        done = true;
                    }
                    if (sendWhenDone == 0) {
                        break;
                    }
                }
                InstantCameraView.AudioBufferInfo buffer;
                if (buffers.isEmpty()) {
                    buffer = new InstantCameraView.AudioBufferInfo();
                } else {
                    buffer = buffers.poll();
                }
                buffer.lastWroteBuffer = 0;
                buffer.results = InstantCameraView.AudioBufferInfo.MAX_SAMPLES;
                for (int a = 0; a < InstantCameraView.AudioBufferInfo.MAX_SAMPLES; a++) {
                    if (audioPresentationTimeUs == -1 && !shouldUseTimestamp) {
                        audioPresentationTimeUs = System.nanoTime() / 1000;
                    }

                    ByteBuffer byteBuffer = buffer.buffer[a];
                    byteBuffer.rewind();
                    readResult = audioRecorder.read(byteBuffer, 2048);
                    onAudioBufferRead(byteBuffer, readResult, a);
                    if (readResult <= 0) {
                        buffer.results = a;
                        if (!running) {
                            buffer.last = true;
                        }
                        break;
                    }
                    if (shouldUseTimestamp) {
                        audioRecorder.getTimestamp(audioTimestamp, AudioTimestamp.TIMEBASE_MONOTONIC);
                        buffer.offset[a] = audioTimestamp.nanoTime / 1000;
                    } else {
                        buffer.offset[a] = audioPresentationTimeUs;
                    }
                    buffer.read[a] = readResult;
                    int bufferDurationUs = 1000000 * readResult / sampleRate / 2;
                    if (!shouldUseTimestamp) {
                        audioPresentationTimeUs += bufferDurationUs;
                    }
                }
                if (buffer.results >= 0 || buffer.last) {
                    if (!running && buffer.results < InstantCameraView.AudioBufferInfo.MAX_SAMPLES) {
                        done = true;
                    }
                    handler.sendMessage(handler.obtainMessage(MSG_AUDIOFRAME_AVAILABLE, buffer));
                } else {
                    if (!running) {
                        done = true;
                    } else {
                        try {
                            buffers.put(buffer);
                        } catch (Exception ignore) {

                        }
                    }
                }
            }
            try {
                audioRecorder.release();
            } catch (Exception e) {
                FileLog.e(e);
            }
            handler.sendMessage(handler.obtainMessage(MSG_STOP_RECORDING, sendWhenDone, 0));
        }
    };

    public abstract void startRecording(File outputFile, android.opengl.EGLContext sharedContext);

    protected final boolean startEncoderThread(File outputFile, android.opengl.EGLContext sharedContext) {
        videoFile = outputFile;
        sharedEglContext = sharedContext;

        synchronized (sync) {
            if (running) {
                return false;
            }
            running = true;
            Thread thread = new Thread(this, "TextureMovieEncoder");
            thread.setPriority(Thread.MAX_PRIORITY);
            thread.start();
            while (!ready) {
                try {
                    sync.wait();
                } catch (InterruptedException ie) {
                    // ignore
                }
            }
        }
        return true;
    }

    protected final void sendStartRecordingMessage() {
        handler.sendMessage(handler.obtainMessage(MSG_START_RECORDING));
    }

    public void stopRecording(int send) {
        handler.sendMessage(handler.obtainMessage(MSG_STOP_RECORDING, send, 0));
    }

    public void frameAvailable(SurfaceTexture st, Integer cameraId, long timestampInternal) {
        synchronized (sync) {
            if (!ready) {
                return;
            }
        }

        long timestamp = st.getTimestamp();
        if (timestamp == 0) {
            zeroTimeStamps++;
            if (zeroTimeStamps > 1) {
                if (BuildVars.LOGS_ENABLED) {
                    FileLog.d(getLogPrefix() + "fix timestamp enabled");
                }
                timestamp = timestampInternal;
            } else {
                return;
            }
        } else {
            zeroTimeStamps = 0;
        }

        handler.sendMessage(handler.obtainMessage(MSG_VIDEOFRAME_AVAILABLE, (int) (timestamp >> 32), (int) timestamp, cameraId));
    }

    @Override
    public void run() {
        Looper.prepare();
        synchronized (sync) {
            handler = new EncoderHandler(this);
            ready = true;
            sync.notify();
        }
        Looper.loop();

        synchronized (sync) {
            ready = false;
        }
    }

    protected void handleAudioFrameAvailable(InstantCameraView.AudioBufferInfo input) {
        if (audioStopedByTime) {
            return;
        }
        buffersToWrite.add(input);
        if (audioFirst == -1) {
            if (videoFirst == -1) {
                if (BuildVars.LOGS_ENABLED) {
                    FileLog.d(getLogPrefix() + "video record not yet started");
                }
                return;
            }
            while (true) {
                boolean ok = false;
                for (int a = 0; a < input.results; a++) {
                    if (a == 0 && Math.abs(videoFirst - input.offset[a]) > 10000000L) {
                        desyncTime = videoFirst - input.offset[a];
                        audioFirst = input.offset[a];
                        ok = true;
                        if (BuildVars.LOGS_ENABLED) {
                            FileLog.d(getLogPrefix() + "detected desync between audio and video " + desyncTime);
                        }
                        break;
                    }
                    if (input.offset[a] >= videoFirst) {
                        input.lastWroteBuffer = a;
                        audioFirst = input.offset[a];
                        ok = true;
                        if (BuildVars.LOGS_ENABLED) {
                            FileLog.d(getLogPrefix() + "found first audio frame at " + a + " timestamp = " + input.offset[a]);
                        }
                        break;
                    } else {
                        if (BuildVars.LOGS_ENABLED) {
                            FileLog.d(getLogPrefix() + "ignore first audio frame at " + a + " timestamp = " + input.offset[a]);
                        }
                    }
                }
                if (!ok) {
                    if (BuildVars.LOGS_ENABLED) {
                        FileLog.d(getLogPrefix() + "first audio frame not found, removing buffers " + input.results);
                    }
                    buffersToWrite.remove(input);
                } else {
                    break;
                }
                if (!buffersToWrite.isEmpty()) {
                    input = buffersToWrite.get(0);
                } else {
                    return;
                }
            }
        }

        if (audioStartTime == -1) {
            audioStartTime = input.offset[input.lastWroteBuffer];
        }
        if (buffersToWrite.size() > 1) {
            input = buffersToWrite.get(0);
        }
        try {
            drainEncoder(false);
        } catch (Exception e) {
            FileLog.e(e);
        }
        try {
            boolean isLast = false;
            while (input != null) {
                int inputBufferIndex = audioEncoder.dequeueInputBuffer(0);
                if (inputBufferIndex >= 0) {
                    ByteBuffer inputBuffer;
                    inputBuffer = audioEncoder.getInputBuffer(inputBufferIndex);
                    long startWriteTime = input.offset[input.lastWroteBuffer];
                    for (int a = input.lastWroteBuffer; a <= input.results; a++) {
                        if (a < input.results) {
                            long totalTime = input.offset[a] - audioStartTime;
                            boolean stopByTime = shouldStopAudioByDuration() && totalTime >= 60_000000;
                            if (!running && (input.offset[a] >= videoLast - desyncTime || stopByTime)) {
                                if (BuildVars.LOGS_ENABLED) {
                                    if (stopByTime) {
                                        FileLog.d(getLogPrefix() + "stop audio encoding because recorded time more than 60s");
                                    } else {
                                        FileLog.d(getLogPrefix() + "stop audio encoding because of stoped video recording at " + input.offset[a] + " last video " + videoLast);
                                    }
                                }
                                audioStopedByTime = true;
                                isLast = true;
                                input = null;
                                buffersToWrite.clear();
                                break;
                            }
                            if (inputBuffer.remaining() < input.read[a]) {
                                input.lastWroteBuffer = a;
                                input = null;
                                break;
                            }
                            inputBuffer.put(input.buffer[a]);
                        }
                        if (a >= input.results - 1) {
                            buffersToWrite.remove(input);
                            if (running) {
                                buffers.put(input);
                            }
                            if (!buffersToWrite.isEmpty()) {
                                input = buffersToWrite.get(0);
                            } else {
                                isLast = input.last;
                                input = null;
                                break;
                            }
                        }
                    }
                    audioEncoder.queueInputBuffer(inputBufferIndex, 0, inputBuffer.position(), startWriteTime == 0 ? 0 : startWriteTime - audioStartTime, isLast ? MediaCodec.BUFFER_FLAG_END_OF_STREAM : 0);
                }
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    protected void handleVideoFrameAvailable(long timestampNanos, Integer cameraId) {
        try {
            drainEncoder(false);
        } catch (Exception e) {
            FileLog.e(e);
        }
        long dt;
        long alphaDt = 0;
        if (useSmartTimestampDelta()) {
            boolean cameraChanged = false;
            if (!lastCameraId.equals(cameraId)) {
                cameraChanged = true;
                lastCameraId = cameraId;
            }
            if (cameraChanged || lastTimestamp == -1) {
                if (currentTimestamp != 0) {
                    //real dt lead to asynchron aduio and video
                    //surface may return wrong measured timestamp so big or negative
                    // `\_(._.)_/`
                    long dtTimestamps = (timestampNanos - lastTimestamp);
                    long dtReal = (System.currentTimeMillis() - lastCommitedFrameTime) * 1000000;
                    if (dtTimestamps < 0 || Math.abs(dtReal - dtTimestamps) > 100_000_000) {
                        dt = dtReal;
                    } else {
                        dt = dtTimestamps;
                    }
                    if (dt < 0) {
                        dt = 0;
                    }
                    alphaDt = 0;
                } else {
                    alphaDt = dt = 0;
                }
                lastTimestamp = timestampNanos;
            } else {
                alphaDt = dt = (timestampNanos - lastTimestamp);
                lastTimestamp = timestampNanos;
            }
        } else {
            if (!lastCameraId.equals(cameraId)) {
                lastTimestamp = -1;
                lastCameraId = cameraId;
            }
            if (lastTimestamp == -1) {
                lastTimestamp = timestampNanos;
                if (currentTimestamp != 0) {
                    dt = (System.currentTimeMillis() - lastCommitedFrameTime) * 1000000;
                } else {
                    dt = 0;
                }
            } else {
                dt = (timestampNanos - lastTimestamp);
                lastTimestamp = timestampNanos;
            }
        }
        lastCommitedFrameTime = System.currentTimeMillis();
        if (!skippedFirst) {
            skippedTime += dt;
            if (skippedTime < 200000000) {
                return;
            }
            skippedFirst = true;
        }
        currentTimestamp += dt;
        if (videoFirst == -1) {
            videoFirst = timestampNanos / 1000;
            if (BuildVars.LOGS_ENABLED) {
                FileLog.d(getLogPrefix() + "first video frame was at " + videoFirst);
            }
        }
        videoLast = timestampNanos;
        drawVideoFrame(alphaDt);
    }

    protected abstract void drawVideoFrame(long alphaDt);

    protected void handleStopRecording(final int send) {
        if (running) {
            sendWhenDone = send;
            running = false;
            return;
        }
        try {
            drainEncoder(true);
        } catch (Exception e) {
            FileLog.e(e);
        }
        if (videoEncoder != null) {
            try {
                videoEncoder.stop();
                videoEncoder.release();
                videoEncoder = null;
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
        if (audioEncoder != null) {
            try {
                audioEncoder.stop();
                audioEncoder.release();
                audioEncoder = null;
                onAudioEncoderStopped();
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
        if (mediaMuxer != null) {
            try {
                mediaMuxer.finishMovie();
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
        onStopRecordingCleanup(send);
        EGL14.eglDestroySurface(eglDisplay, eglSurface);
        eglSurface = EGL14.EGL_NO_SURFACE;
        if (surface != null) {
            surface.release();
            surface = null;
        }
        if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
            EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
            EGL14.eglDestroyContext(eglDisplay, eglContext);
            EGL14.eglReleaseThread();
            EGL14.eglTerminate(eglDisplay);
        }
        eglDisplay = EGL14.EGL_NO_DISPLAY;
        eglContext = EGL14.EGL_NO_CONTEXT;
        eglConfig = null;
        handler.exit();
        afterRecordingStopped(send);
    }

    protected void prepareEncoder() {
        beforePrepareEncoder();
        int sampleRate = getAudioSampleRate();
        try {
            int recordBufferSize = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
            if (recordBufferSize <= 0) {
                recordBufferSize = 3584;
            }
            int bufferSize = 2048 * 24;
            if (bufferSize < recordBufferSize) {
                bufferSize = ((recordBufferSize / 2048) + 1) * 2048 * 2;
            }
            for (int a = 0; a < 3; a++) {
                buffers.add(new InstantCameraView.AudioBufferInfo());
            }
            audioRecorder = new AudioRecord(MediaRecorder.AudioSource.DEFAULT, sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufferSize);
            audioRecorder.startRecording();
            if (BuildVars.LOGS_ENABLED) {
                FileLog.d(getLogPrefix() + "initied audio record with channels " + audioRecorder.getChannelCount() + " sample rate = " + audioRecorder.getSampleRate() + " bufferSize = " + bufferSize);
            }
            Thread thread = new Thread(recorderRunnable);
            thread.setPriority(Thread.MAX_PRIORITY);
            thread.start();

            audioBufferInfo = new MediaCodec.BufferInfo();
            videoBufferInfo = new MediaCodec.BufferInfo();

            MediaFormat audioFormat = new MediaFormat();
            audioFormat.setString(MediaFormat.KEY_MIME, AUDIO_MIME_TYPE);
            audioFormat.setInteger(MediaFormat.KEY_SAMPLE_RATE, sampleRate);
            audioFormat.setInteger(MediaFormat.KEY_CHANNEL_COUNT, 1);
            audioFormat.setInteger(MediaFormat.KEY_BIT_RATE, getAudioBitrate());
            audioFormat.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 2048 * InstantCameraView.AudioBufferInfo.MAX_SAMPLES);

            audioEncoder = MediaCodec.createEncoderByType(AUDIO_MIME_TYPE);
            audioEncoder.configure(audioFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            audioEncoder.start();

            videoEncoder = MediaCodec.createEncoderByType(VIDEO_MIME_TYPE);
            firstEncode = true;

            MediaFormat format = MediaFormat.createVideoFormat(VIDEO_MIME_TYPE, videoWidth, videoHeight);

            format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
            format.setInteger(MediaFormat.KEY_BIT_RATE, videoBitrate);
            format.setInteger(MediaFormat.KEY_FRAME_RATE, FRAME_RATE);
            format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, IFRAME_INTERVAL);

            videoEncoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            surface = videoEncoder.createInputSurface();
            videoEncoder.start();

            Mp4Movie movie = new Mp4Movie();
            movie.setCacheFile(videoFile);
            movie.setRotation(0);
            movie.setSize(videoWidth, videoHeight);
            mediaMuxer = new MP4Builder().createMovie(movie, isSecretChat());
            afterMuxerCreated();
        } catch (Exception ioe) {
            throw new RuntimeException(ioe);
        }

        if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
            throw new RuntimeException("EGL already set up");
        }

        eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
        if (eglDisplay == EGL14.EGL_NO_DISPLAY) {
            throw new RuntimeException("unable to get EGL14 display");
        }
        int[] version = new int[2];
        if (!EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) {
            eglDisplay = null;
            throw new RuntimeException("unable to initialize EGL14");
        }

        if (eglContext == EGL14.EGL_NO_CONTEXT) {
            int renderableType = EGL14.EGL_OPENGL_ES2_BIT;

            int[] attribList = {
                    EGL14.EGL_RED_SIZE, 8,
                    EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_ALPHA_SIZE, 8,
                    EGL14.EGL_RENDERABLE_TYPE, renderableType,
                    0x3142, 1,
                    EGL14.EGL_NONE
            };
            android.opengl.EGLConfig[] configs = new android.opengl.EGLConfig[1];
            int[] numConfigs = new int[1];
            if (!EGL14.eglChooseConfig(eglDisplay, attribList, 0, configs, 0, configs.length, numConfigs, 0)) {
                throw new RuntimeException("Unable to find a suitable EGLConfig");
            }

            int[] attrib2_list = {
                    EGL14.EGL_CONTEXT_CLIENT_VERSION, 2,
                    EGL14.EGL_NONE
            };
            eglContext = EGL14.eglCreateContext(eglDisplay, configs[0], sharedEglContext, attrib2_list, 0);
            eglConfig = configs[0];
        }

        int[] values = new int[1];
        EGL14.eglQueryContext(eglDisplay, eglContext, EGL14.EGL_CONTEXT_CLIENT_VERSION, values, 0);

        if (eglSurface != EGL14.EGL_NO_SURFACE) {
            throw new IllegalStateException("surface already created");
        }

        int[] surfaceAttribs = {
                EGL14.EGL_NONE
        };
        eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, eglConfig, surface, surfaceAttribs, 0);
        if (eglSurface == null) {
            throw new RuntimeException("surface was null");
        }

        if (!EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) {
            if (BuildVars.LOGS_ENABLED) {
                FileLog.e("eglMakeCurrent failed " + GLUtils.getEGLErrorString(EGL14.eglGetError()));
            }
            throw new RuntimeException("eglMakeCurrent failed");
        }
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        afterEglReady();

        drawProgram = CameraGLUtils.createProgram(getFragmentShaderSource());
        if (drawProgram > 0) {
            positionHandle = GLES20.glGetAttribLocation(drawProgram, "aPosition");
            textureHandle = GLES20.glGetAttribLocation(drawProgram, "aTextureCoord");
            vertexMatrixHandle = GLES20.glGetUniformLocation(drawProgram, "uMVPMatrix");
            textureMatrixHandle = GLES20.glGetUniformLocation(drawProgram, "uSTMatrix");
            afterShaderLinked();
        }
    }

    protected void didWriteData(File file, long availableSize, boolean last) {
    }

    public Surface getInputSurface() {
        return surface;
    }

    public void drainEncoder(boolean endOfStream) throws Exception {
        if (endOfStream) {
            videoEncoder.signalEndOfInputStream();
        }

        while (true) {
            int encoderStatus = videoEncoder.dequeueOutputBuffer(videoBufferInfo, 10000);
            if (encoderStatus == MediaCodec.INFO_TRY_AGAIN_LATER) {
                if (!endOfStream) {
                    break;
                }
            } else if (encoderStatus == MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED) {
            } else if (encoderStatus == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                MediaFormat newFormat = videoEncoder.getOutputFormat();
                if (videoTrackIndex == -5) {
                    videoTrackIndex = mediaMuxer.addTrack(newFormat, false);
                    if (newFormat.containsKey(MediaFormat.KEY_PREPEND_HEADER_TO_SYNC_FRAMES) && newFormat.getInteger(MediaFormat.KEY_PREPEND_HEADER_TO_SYNC_FRAMES) == 1) {
                        ByteBuffer spsBuff = newFormat.getByteBuffer("csd-0");
                        ByteBuffer ppsBuff = newFormat.getByteBuffer("csd-1");
                        prependHeaderSize = spsBuff.limit() + ppsBuff.limit();
                    }
                }
            } else if (encoderStatus >= 0) {
                ByteBuffer encodedData;
                encodedData = videoEncoder.getOutputBuffer(encoderStatus);
                if (encodedData == null) {
                    throw new RuntimeException("encoderOutputBuffer " + encoderStatus + " was null");
                }
                if (videoBufferInfo.size > 1) {
                    if ((videoBufferInfo.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        if (prependHeaderSize != 0 && (videoBufferInfo.flags & MediaCodec.BUFFER_FLAG_KEY_FRAME) != 0) {
                            videoBufferInfo.offset += prependHeaderSize;
                            videoBufferInfo.size -= prependHeaderSize;
                        }
                        if (firstEncode && (videoBufferInfo.flags & MediaCodec.BUFFER_FLAG_KEY_FRAME) != 0) {
                            if (videoBufferInfo.size > 100) {
                                encodedData.position(videoBufferInfo.offset);
                                byte[] temp = new byte[100];
                                encodedData.get(temp);
                                int nalCount = 0;
                                for (int a = 0; a < temp.length - 4; a++) {
                                    if (temp[a] == 0 && temp[a + 1] == 0 && temp[a + 2] == 0 && temp[a + 3] == 1) {
                                        nalCount++;
                                        if (nalCount > 1) {
                                            videoBufferInfo.offset += a;
                                            videoBufferInfo.size -= a;
                                            break;
                                        }
                                    }
                                }
                            }
                            firstEncode = false;
                        }
                        long availableSize = mediaMuxer.writeSampleData(videoTrackIndex, encodedData, videoBufferInfo, true);
                        if (availableSize != 0) {
                            didWriteData(videoFile, availableSize, false);
                        }
                    } else if (videoTrackIndex == -5) {
                        byte[] csd = new byte[videoBufferInfo.size];
                        encodedData.limit(videoBufferInfo.offset + videoBufferInfo.size);
                        encodedData.position(videoBufferInfo.offset);
                        encodedData.get(csd);
                        ByteBuffer sps = null;
                        ByteBuffer pps = null;
                        for (int a = videoBufferInfo.size - 1; a >= 0; a--) {
                            if (a > 3) {
                                if (csd[a] == 1 && csd[a - 1] == 0 && csd[a - 2] == 0 && csd[a - 3] == 0) {
                                    sps = ByteBuffer.allocate(a - 3);
                                    pps = ByteBuffer.allocate(videoBufferInfo.size - (a - 3));
                                    sps.put(csd, 0, a - 3).position(0);
                                    pps.put(csd, a - 3, videoBufferInfo.size - (a - 3)).position(0);
                                    break;
                                }
                            } else {
                                break;
                            }
                        }

                        MediaFormat newFormat = MediaFormat.createVideoFormat("video/avc", videoWidth, videoHeight);
                        if (sps != null && pps != null) {
                            newFormat.setByteBuffer("csd-0", sps);
                            newFormat.setByteBuffer("csd-1", pps);
                        }
                        videoTrackIndex = mediaMuxer.addTrack(newFormat, false);
                    }
                }
                videoEncoder.releaseOutputBuffer(encoderStatus, false);
                if ((videoBufferInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    break;
                }
            }
        }

        while (true) {
            int encoderStatus = audioEncoder.dequeueOutputBuffer(audioBufferInfo, 0);
            if (encoderStatus == MediaCodec.INFO_TRY_AGAIN_LATER) {
                if (!endOfStream || !running && sendWhenDone == 0) {
                    break;
                }
            } else if (encoderStatus == MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED) {
            } else if (encoderStatus == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                MediaFormat newFormat = audioEncoder.getOutputFormat();
                if (audioTrackIndex == -5) {
                    audioTrackIndex = mediaMuxer.addTrack(newFormat, true);
                }
            } else if (encoderStatus >= 0) {
                ByteBuffer encodedData;
                encodedData = audioEncoder.getOutputBuffer(encoderStatus);
                if (encodedData == null) {
                    throw new RuntimeException("encoderOutputBuffer " + encoderStatus + " was null");
                }
                if ((audioBufferInfo.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                    audioBufferInfo.size = 0;
                }
                if (audioBufferInfo.size != 0) {
                    long availableSize = mediaMuxer.writeSampleData(audioTrackIndex, encodedData, audioBufferInfo, false);
                    if (availableSize != 0) {
                        didWriteData(videoFile, availableSize, false);
                    }
                }
                audioEncoder.releaseOutputBuffer(encoderStatus, false);
                if ((audioBufferInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    break;
                }
            }
        }
    }

    @Override
    protected void finalize() throws Throwable {
        try {
            if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
                EGL14.eglDestroyContext(eglDisplay, eglContext);
                EGL14.eglReleaseThread();
                EGL14.eglTerminate(eglDisplay);
                eglDisplay = EGL14.EGL_NO_DISPLAY;
                eglContext = EGL14.EGL_NO_CONTEXT;
                eglConfig = null;
            }
        } finally {
            super.finalize();
        }
    }

    protected abstract String getLogPrefix();

    protected abstract int getAudioSampleRate();

    protected abstract int getAudioBitrate();

    protected abstract boolean isSecretChat();

    protected abstract boolean useAudioTimestamp();

    protected abstract boolean useSmartTimestampDelta();

    protected abstract boolean shouldStopAudioByDuration();

    protected abstract String getFragmentShaderSource();

    protected void onAudioBufferRead(ByteBuffer byteBuffer, int readResult, int sampleIndex) {
    }

    protected void beforePrepareEncoder() {
    }

    protected void afterMuxerCreated() {
    }

    protected void afterEglReady() {
    }

    protected void afterShaderLinked() {
    }

    protected void onAudioEncoderStopped() {
    }

    protected void onStopRecordingCleanup(int send) {
    }

    protected void afterRecordingStopped(int send) {
    }

    private static class EncoderHandler extends Handler {
        private final WeakReference<BaseVideoRecorder> mWeakEncoder;

        public EncoderHandler(BaseVideoRecorder encoder) {
            mWeakEncoder = new WeakReference<>(encoder);
        }

        @Override
        public void handleMessage(Message inputMessage) {
            int what = inputMessage.what;

            BaseVideoRecorder encoder = mWeakEncoder.get();
            if (encoder == null) {
                return;
            }

            switch (what) {
                case MSG_START_RECORDING: {
                    try {
                        if (BuildVars.LOGS_ENABLED) {
                            FileLog.e("start encoder");
                        }
                        encoder.prepareEncoder();
                    } catch (Exception e) {
                        FileLog.e(e);
                        encoder.handleStopRecording(0);
                        Looper.myLooper().quit();
                    }
                    break;
                }
                case MSG_STOP_RECORDING: {
                    if (BuildVars.LOGS_ENABLED) {
                        FileLog.e("stop encoder");
                    }
                    encoder.handleStopRecording(inputMessage.arg1);
                    break;
                }
                case MSG_VIDEOFRAME_AVAILABLE: {
                    long timestamp = (((long) inputMessage.arg1) << 32) | (((long) inputMessage.arg2) & 0xffffffffL);
                    Integer cameraId = (Integer) inputMessage.obj;
                    encoder.handleVideoFrameAvailable(timestamp, cameraId);
                    break;
                }
                case MSG_AUDIOFRAME_AVAILABLE: {
                    encoder.handleAudioFrameAvailable((InstantCameraView.AudioBufferInfo) inputMessage.obj);
                    break;
                }
            }
        }

        public void exit() {
            Looper.myLooper().quit();
        }
    }
}
