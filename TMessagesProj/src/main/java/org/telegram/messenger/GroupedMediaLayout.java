package org.telegram.messenger;

import static org.telegram.messenger.MessageObject.POSITION_FLAG_BOTTOM;
import static org.telegram.messenger.MessageObject.POSITION_FLAG_LEFT;
import static org.telegram.messenger.MessageObject.POSITION_FLAG_RIGHT;
import static org.telegram.messenger.MessageObject.POSITION_FLAG_TOP;

import java.util.ArrayList;

/**
 * Shared layout calculation for grouped media: chat message groups
 * ({@link MessageObject.GroupedMessages}), the attach preview
 * ({@code ChatAttachAlertPhotoLayoutPreview.GroupCalculator}) and article collages
 * ({@code ArticleViewer.BlockCollageCell.GroupedMessages}).
 */
public final class GroupedMediaLayout {

    public static final int SIDE_MODE_MESSAGE = 0;
    public static final int SIDE_MODE_PREVIEW = 1;
    public static final int SIDE_MODE_ARTICLE = 2;

    private static final float MAX_SIZE_HEIGHT = 814.0f;

    private GroupedMediaLayout() {
    }

    public static final class Result {
        public int maxX;
        public boolean hasSibling;
    }

    private static class MessageGroupedLayoutAttempt {

        public int[] lineCounts;
        public float[] heights;

        public MessageGroupedLayoutAttempt(int i1, int i2, float f1, float f2) {
            lineCounts = new int[]{i1, i2};
            heights = new float[]{f1, f2};
        }

        public MessageGroupedLayoutAttempt(int i1, int i2, int i3, float f1, float f2, float f3) {
            lineCounts = new int[]{i1, i2, i3};
            heights = new float[]{f1, f2, f3};
        }

        public MessageGroupedLayoutAttempt(int i1, int i2, int i3, int i4, float f1, float f2, float f3, float f4) {
            lineCounts = new int[]{i1, i2, i3, i4};
            heights = new float[]{f1, f2, f3, f4};
        }
    }

    public static MessageObject.GroupedMessagePosition createPosition(int index, int count, float aspectRatio) {
        MessageObject.GroupedMessagePosition position = new MessageObject.GroupedMessagePosition();
        position.last = index == count - 1;
        position.aspectRatio = aspectRatio;
        return position;
    }

    private static float multiHeight(float[] array, int start, int end, int maxSizeWidth) {
        float sum = 0;
        for (int a = start; a < end; a++) {
            sum += array[a];
        }
        return maxSizeWidth / sum;
    }

    /**
     * Calculates positions for {@code count} grouped items (count >= 2) whose {@link MessageObject.GroupedMessagePosition}
     * objects are already present in {@code posArray} with their aspect ratios filled in.
     *
     * @param sideMode determines column/span layout specifics:
     *                 {@link #SIDE_MODE_MESSAGE} - chat message groups (respects {@code isOut}, sets sibling flags);
     *                 {@link #SIDE_MODE_PREVIEW} - attach preview (left span fix, right-column items start at column 1);
     *                 {@link #SIDE_MODE_ARTICLE} - article collage (right-side span offsets, no min-height clamps).
     * @return layout result or {@code null} if no suitable attempt was found.
     */
    public static Result calculate(
            ArrayList<MessageObject.GroupedMessagePosition> posArray,
            int count,
            int maxSizeWidth,
            boolean isOut,
            int sideMode,
            boolean clampSpecialMinHeight,
            boolean clampFlowMinHeight
    ) {
        if (count <= 1) {
            return null;
        }

        float averageAspectRatio = 1.0f;
        boolean forceCalc = false;
        StringBuilder proportionsBuilder = new StringBuilder();
        for (int a = 0; a < posArray.size(); a++) {
            float aspectRatio = posArray.get(a).aspectRatio;
            if (aspectRatio > 1.2f) {
                proportionsBuilder.append('w');
            } else if (aspectRatio < 0.8f) {
                proportionsBuilder.append('n');
            } else {
                proportionsBuilder.append('q');
            }
            averageAspectRatio += aspectRatio;
            if (aspectRatio > 2.0f) {
                forceCalc = true;
            }
        }
        String proportions = proportionsBuilder.toString();

        int minHeight = AndroidUtilities.dp(120);
        int minWidth = (int) (AndroidUtilities.dp(120) / (Math.min(AndroidUtilities.displaySize.x, AndroidUtilities.displaySize.y) / (float) maxSizeWidth));
        int paddingsWidth = (int) (AndroidUtilities.dp(40) / (Math.min(AndroidUtilities.displaySize.x, AndroidUtilities.displaySize.y) / (float) maxSizeWidth));

        float maxAspectRatio = maxSizeWidth / MAX_SIZE_HEIGHT;
        averageAspectRatio = averageAspectRatio / count;

        float minH = AndroidUtilities.dp(100) / MAX_SIZE_HEIGHT;

        boolean hasSibling = false;

        if (!forceCalc && (count == 2 || count == 3 || count == 4)) {
            if (count == 2) {
                MessageObject.GroupedMessagePosition position1 = posArray.get(0);
                MessageObject.GroupedMessagePosition position2 = posArray.get(1);
                if (proportions.equals("ww") && averageAspectRatio > 1.4 * maxAspectRatio && position1.aspectRatio - position2.aspectRatio < 0.2) {
                    float height = Math.round(Math.min(maxSizeWidth / position1.aspectRatio, Math.min(maxSizeWidth / position2.aspectRatio, MAX_SIZE_HEIGHT / 2.0f))) / MAX_SIZE_HEIGHT;
                    position1.set(0, 0, 0, 0, maxSizeWidth, height, POSITION_FLAG_LEFT | POSITION_FLAG_RIGHT | POSITION_FLAG_TOP);
                    position2.set(0, 0, 1, 1, maxSizeWidth, height, POSITION_FLAG_LEFT | POSITION_FLAG_RIGHT | POSITION_FLAG_BOTTOM);
                } else if (proportions.equals("ww") || proportions.equals("qq")) {
                    int width = maxSizeWidth / 2;
                    float height = Math.round(Math.min(width / position1.aspectRatio, Math.min(width / position2.aspectRatio, MAX_SIZE_HEIGHT))) / MAX_SIZE_HEIGHT;
                    position1.set(0, 0, 0, 0, width, height, POSITION_FLAG_LEFT | POSITION_FLAG_BOTTOM | POSITION_FLAG_TOP);
                    position2.set(1, 1, 0, 0, width, height, POSITION_FLAG_RIGHT | POSITION_FLAG_BOTTOM | POSITION_FLAG_TOP);
                } else {
                    int secondWidth = (int) Math.max(0.4f * maxSizeWidth, Math.round((maxSizeWidth / position1.aspectRatio / (1.0f / position1.aspectRatio + 1.0f / position2.aspectRatio))));
                    int firstWidth = maxSizeWidth - secondWidth;
                    if (firstWidth < minWidth) {
                        int diff = minWidth - firstWidth;
                        firstWidth = minWidth;
                        secondWidth -= diff;
                    }

                    float height = Math.min(MAX_SIZE_HEIGHT, Math.round(Math.min(firstWidth / position1.aspectRatio, secondWidth / position2.aspectRatio))) / MAX_SIZE_HEIGHT;
                    position1.set(0, 0, 0, 0, firstWidth, height, POSITION_FLAG_LEFT | POSITION_FLAG_BOTTOM | POSITION_FLAG_TOP);
                    position2.set(1, 1, 0, 0, secondWidth, height, POSITION_FLAG_RIGHT | POSITION_FLAG_BOTTOM | POSITION_FLAG_TOP);
                }
            } else if (count == 3) {
                MessageObject.GroupedMessagePosition position1 = posArray.get(0);
                MessageObject.GroupedMessagePosition position2 = posArray.get(1);
                MessageObject.GroupedMessagePosition position3 = posArray.get(2);
                if (proportions.charAt(0) == 'n') {
                    float thirdHeight = Math.min(MAX_SIZE_HEIGHT * 0.5f, Math.round(position2.aspectRatio * maxSizeWidth / (position3.aspectRatio + position2.aspectRatio)));
                    float secondHeight = MAX_SIZE_HEIGHT - thirdHeight;
                    int rightWidth = (int) Math.max(minWidth, Math.min(maxSizeWidth * 0.5f, Math.round(Math.min(thirdHeight * position3.aspectRatio, secondHeight * position2.aspectRatio))));

                    int leftWidth = Math.round(Math.min(MAX_SIZE_HEIGHT * position1.aspectRatio + paddingsWidth, maxSizeWidth - rightWidth));
                    position1.set(0, 0, 0, 1, leftWidth, 1.0f, POSITION_FLAG_LEFT | POSITION_FLAG_BOTTOM | POSITION_FLAG_TOP);

                    position2.set(1, 1, 0, 0, rightWidth, secondHeight / MAX_SIZE_HEIGHT, POSITION_FLAG_RIGHT | POSITION_FLAG_TOP);
                    int position3MinX = sideMode == SIDE_MODE_PREVIEW ? 1 : 0;
                    position3.set(position3MinX, 1, 1, 1, rightWidth, thirdHeight / MAX_SIZE_HEIGHT, POSITION_FLAG_RIGHT | POSITION_FLAG_BOTTOM);
                    position3.spanSize = maxSizeWidth;

                    position1.siblingHeights = new float[]{thirdHeight / MAX_SIZE_HEIGHT, secondHeight / MAX_SIZE_HEIGHT};

                    if (sideMode == SIDE_MODE_MESSAGE) {
                        if (isOut) {
                            position1.spanSize = maxSizeWidth - rightWidth;
                        } else {
                            position2.spanSize = maxSizeWidth - leftWidth;
                            position3.leftSpanOffset = leftWidth;
                        }
                        hasSibling = true;
                    } else if (sideMode == SIDE_MODE_PREVIEW) {
                        position1.spanSize = maxSizeWidth - rightWidth;
                    } else {
                        position2.spanSize = maxSizeWidth - leftWidth;
                        position3.leftSpanOffset = leftWidth;
                        hasSibling = true;
                    }
                } else {
                    float firstHeight = Math.round(Math.min(maxSizeWidth / position1.aspectRatio, MAX_SIZE_HEIGHT * 0.66f)) / MAX_SIZE_HEIGHT;
                    position1.set(0, 1, 0, 0, maxSizeWidth, firstHeight, POSITION_FLAG_LEFT | POSITION_FLAG_RIGHT | POSITION_FLAG_TOP);

                    int width = maxSizeWidth / 2;
                    float secondHeight = Math.min(MAX_SIZE_HEIGHT - firstHeight, Math.round(Math.min(width / position2.aspectRatio, width / position3.aspectRatio))) / MAX_SIZE_HEIGHT;
                    if (clampSpecialMinHeight && secondHeight < minH) {
                        secondHeight = minH;
                    }
                    position2.set(0, 0, 1, 1, width, secondHeight, POSITION_FLAG_LEFT | POSITION_FLAG_BOTTOM);
                    position3.set(1, 1, 1, 1, width, secondHeight, POSITION_FLAG_RIGHT | POSITION_FLAG_BOTTOM);
                }
            } else {
                MessageObject.GroupedMessagePosition position1 = posArray.get(0);
                MessageObject.GroupedMessagePosition position2 = posArray.get(1);
                MessageObject.GroupedMessagePosition position3 = posArray.get(2);
                MessageObject.GroupedMessagePosition position4 = posArray.get(3);
                if (proportions.charAt(0) == 'w') {
                    float h0 = Math.round(Math.min(maxSizeWidth / position1.aspectRatio, MAX_SIZE_HEIGHT * 0.66f)) / MAX_SIZE_HEIGHT;
                    position1.set(0, 2, 0, 0, maxSizeWidth, h0, POSITION_FLAG_LEFT | POSITION_FLAG_RIGHT | POSITION_FLAG_TOP);

                    float h = Math.round(maxSizeWidth / (position2.aspectRatio + position3.aspectRatio + position4.aspectRatio));
                    int w0 = (int) Math.max(minWidth, Math.min(maxSizeWidth * 0.4f, h * position2.aspectRatio));
                    int w2 = (int) Math.max(Math.max(minWidth, maxSizeWidth * 0.33f), h * position4.aspectRatio);
                    int w1 = maxSizeWidth - w0 - w2;
                    if (clampSpecialMinHeight && w1 < AndroidUtilities.dp(58)) {
                        int diff = AndroidUtilities.dp(58) - w1;
                        w1 = AndroidUtilities.dp(58);
                        w0 -= diff / 2;
                        w2 -= (diff - diff / 2);
                    }
                    h = Math.min(MAX_SIZE_HEIGHT - h0, h);
                    h /= MAX_SIZE_HEIGHT;
                    if (clampSpecialMinHeight && h < minH) {
                        h = minH;
                    }
                    position2.set(0, 0, 1, 1, w0, h, POSITION_FLAG_LEFT | POSITION_FLAG_BOTTOM);
                    position3.set(1, 1, 1, 1, w1, h, POSITION_FLAG_BOTTOM);
                    position4.set(2, 2, 1, 1, w2, h, POSITION_FLAG_RIGHT | POSITION_FLAG_BOTTOM);
                } else {
                    int w = Math.max(minWidth, Math.round(MAX_SIZE_HEIGHT / (1.0f / position2.aspectRatio + 1.0f / position3.aspectRatio + 1.0f / position4.aspectRatio)));
                    float h0 = Math.min(0.33f, Math.max(minHeight, w / position2.aspectRatio) / MAX_SIZE_HEIGHT);
                    float h1 = Math.min(0.33f, Math.max(minHeight, w / position3.aspectRatio) / MAX_SIZE_HEIGHT);
                    float h2 = 1.0f - h0 - h1;
                    int w0 = Math.round(Math.min(MAX_SIZE_HEIGHT * position1.aspectRatio + paddingsWidth, maxSizeWidth - w));

                    position1.set(0, 0, 0, 2, w0, h0 + h1 + h2, POSITION_FLAG_LEFT | POSITION_FLAG_TOP | POSITION_FLAG_BOTTOM);

                    position2.set(1, 1, 0, 0, w, h0, POSITION_FLAG_RIGHT | POSITION_FLAG_TOP);
                    int rightMinX = sideMode == SIDE_MODE_PREVIEW ? 1 : 0;
                    position3.set(rightMinX, 1, 1, 1, w, h1, POSITION_FLAG_RIGHT);
                    position3.spanSize = maxSizeWidth;
                    position4.set(rightMinX, 1, 2, 2, w, h2, POSITION_FLAG_RIGHT | POSITION_FLAG_BOTTOM);
                    position4.spanSize = maxSizeWidth;

                    position1.siblingHeights = new float[]{h0, h1, h2};
                    if (sideMode == SIDE_MODE_MESSAGE) {
                        if (isOut) {
                            position1.spanSize = maxSizeWidth - w;
                        } else {
                            position2.spanSize = maxSizeWidth - w0;
                            position3.leftSpanOffset = w0;
                            position4.leftSpanOffset = w0;
                        }
                        hasSibling = true;
                    } else if (sideMode == SIDE_MODE_PREVIEW) {
                        position1.spanSize = maxSizeWidth - w;
                    } else {
                        position2.spanSize = maxSizeWidth - w0;
                        position3.leftSpanOffset = w0;
                        position4.leftSpanOffset = w0;
                        hasSibling = true;
                    }
                }
            }
        } else {
            float[] croppedRatios = new float[posArray.size()];
            for (int a = 0; a < count; a++) {
                if (averageAspectRatio > 1.1f) {
                    croppedRatios[a] = Math.max(1.0f, posArray.get(a).aspectRatio);
                } else {
                    croppedRatios[a] = Math.min(1.0f, posArray.get(a).aspectRatio);
                }
                croppedRatios[a] = Math.max(0.66667f, Math.min(1.7f, croppedRatios[a]));
            }

            int firstLine;
            int secondLine;
            int thirdLine;
            int fourthLine;
            ArrayList<MessageGroupedLayoutAttempt> attempts = new ArrayList<>();
            for (firstLine = 1; firstLine < croppedRatios.length; firstLine++) {
                secondLine = croppedRatios.length - firstLine;
                if (firstLine > 3 || secondLine > 3) {
                    continue;
                }
                attempts.add(new MessageGroupedLayoutAttempt(firstLine, secondLine, multiHeight(croppedRatios, 0, firstLine, maxSizeWidth), multiHeight(croppedRatios, firstLine, croppedRatios.length, maxSizeWidth)));
            }

            for (firstLine = 1; firstLine < croppedRatios.length - 1; firstLine++) {
                for (secondLine = 1; secondLine < croppedRatios.length - firstLine; secondLine++) {
                    thirdLine = croppedRatios.length - firstLine - secondLine;
                    if (firstLine > 3 || secondLine > (averageAspectRatio < 0.85f ? 4 : 3) || thirdLine > 3) {
                        continue;
                    }
                    attempts.add(new MessageGroupedLayoutAttempt(firstLine, secondLine, thirdLine, multiHeight(croppedRatios, 0, firstLine, maxSizeWidth), multiHeight(croppedRatios, firstLine, firstLine + secondLine, maxSizeWidth), multiHeight(croppedRatios, firstLine + secondLine, croppedRatios.length, maxSizeWidth)));
                }
            }

            for (firstLine = 1; firstLine < croppedRatios.length - 2; firstLine++) {
                for (secondLine = 1; secondLine < croppedRatios.length - firstLine; secondLine++) {
                    for (thirdLine = 1; thirdLine < croppedRatios.length - firstLine - secondLine; thirdLine++) {
                        fourthLine = croppedRatios.length - firstLine - secondLine - thirdLine;
                        if (firstLine > 3 || secondLine > 3 || thirdLine > 3 || fourthLine > 3) {
                            continue;
                        }
                        attempts.add(new MessageGroupedLayoutAttempt(firstLine, secondLine, thirdLine, fourthLine, multiHeight(croppedRatios, 0, firstLine, maxSizeWidth), multiHeight(croppedRatios, firstLine, firstLine + secondLine, maxSizeWidth), multiHeight(croppedRatios, firstLine + secondLine, firstLine + secondLine + thirdLine, maxSizeWidth), multiHeight(croppedRatios, firstLine + secondLine + thirdLine, croppedRatios.length, maxSizeWidth)));
                    }
                }
            }

            MessageGroupedLayoutAttempt optimal = null;
            float optimalDiff = 0.0f;
            float maxHeight = maxSizeWidth / 3 * 4;
            for (int a = 0; a < attempts.size(); a++) {
                MessageGroupedLayoutAttempt attempt = attempts.get(a);
                float height = 0;
                float minLineHeight = Float.MAX_VALUE;
                for (int b = 0; b < attempt.heights.length; b++) {
                    height += attempt.heights[b];
                    if (attempt.heights[b] < minLineHeight) {
                        minLineHeight = attempt.heights[b];
                    }
                }

                float diff = Math.abs(height - maxHeight);
                if (attempt.lineCounts.length > 1) {
                    if (attempt.lineCounts[0] > attempt.lineCounts[1] || (attempt.lineCounts.length > 2 && attempt.lineCounts[1] > attempt.lineCounts[2]) || (attempt.lineCounts.length > 3 && attempt.lineCounts[2] > attempt.lineCounts[3])) {
                        diff *= 1.2f;
                    }
                }

                if (minLineHeight < minWidth) {
                    diff *= 1.5f;
                }

                if (optimal == null || diff < optimalDiff) {
                    optimal = attempt;
                    optimalDiff = diff;
                }
            }
            if (optimal == null) {
                return null;
            }

            int index = 0;

            for (int i = 0; i < optimal.lineCounts.length; i++) {
                int c = optimal.lineCounts[i];
                float lineHeight = optimal.heights[i];
                int spanLeft = maxSizeWidth;
                MessageObject.GroupedMessagePosition posToFix = null;
                for (int k = 0; k < c; k++) {
                    float ratio = croppedRatios[index];
                    int width = (int) (ratio * lineHeight);
                    spanLeft -= width;
                    MessageObject.GroupedMessagePosition pos = posArray.get(index);
                    int flags = 0;
                    if (i == 0) {
                        flags |= POSITION_FLAG_TOP;
                    }
                    if (i == optimal.lineCounts.length - 1) {
                        flags |= POSITION_FLAG_BOTTOM;
                    }
                    if (k == 0) {
                        flags |= POSITION_FLAG_LEFT;
                        if (sideMode == SIDE_MODE_PREVIEW || (sideMode == SIDE_MODE_MESSAGE && isOut)) {
                            posToFix = pos;
                        }
                    }
                    if (k == c - 1) {
                        flags |= POSITION_FLAG_RIGHT;
                        if (sideMode != SIDE_MODE_MESSAGE || !isOut) {
                            posToFix = pos;
                        }
                    }
                    float height = lineHeight / MAX_SIZE_HEIGHT;
                    if (clampFlowMinHeight) {
                        height = Math.max(minH, height);
                    }
                    pos.set(k, k, i, i, width, height, flags);
                    index++;
                }
                if (posToFix != null) {
                    posToFix.pw += spanLeft;
                    posToFix.spanSize += spanLeft;
                }
            }
        }

        Result result = new Result();
        result.hasSibling = hasSibling;
        int maxX = 0;
        for (int a = 0; a < posArray.size(); a++) {
            int posMaxX = posArray.get(a).maxX;
            if (posMaxX > maxX) {
                maxX = posMaxX;
            }
        }
        result.maxX = maxX;
        return result;
    }
}
