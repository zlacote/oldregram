package org.telegram.ui;

import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;

import org.telegram.messenger.NotificationCenter;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.AvatarProgressController;
import org.telegram.ui.Components.ImageUpdater;
import org.telegram.ui.Components.RadialProgressView;

/**
 * Common avatar upload / ImageUpdater plumbing shared by ChannelCreateActivity,
 * GroupCreateFinalActivity and ChatEditActivity.
 */
public abstract class BaseChatEditActivity extends BaseFragment implements ImageUpdater.ImageUpdaterDelegate, NotificationCenter.NotificationCenterDelegate {

    public BaseChatEditActivity(Bundle args) {
        super(args);
    }

    protected AvatarProgressController avatarProgressController;
    protected RadialProgressView avatarProgressView;
    protected AvatarDrawable avatarDrawable;
    protected ImageUpdater imageUpdater;

    @Override
    public void onUploadProgressChanged(float progress) {
        if (avatarProgressView == null) {
            return;
        }
        avatarProgressView.setProgress(progress);
    }

    @Override
    public void didStartUpload(boolean isVideo) {
        if (avatarProgressView == null) {
            return;
        }
        avatarProgressView.setProgress(0.0f);
    }

    protected void showAvatarProgress(boolean show, boolean animated) {
        if (avatarProgressController != null) {
            avatarProgressController.show(show, animated);
        }
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (imageUpdater != null) {
            imageUpdater.onActivityResult(requestCode, resultCode, data);
        }
    }

    @Override
    public void dismissCurrentDialog() {
        if (imageUpdater != null && imageUpdater.dismissCurrentDialog(visibleDialog)) {
            return;
        }
        super.dismissCurrentDialog();
    }

    @Override
    public boolean dismissDialogOnPause(Dialog dialog) {
        return (imageUpdater == null || imageUpdater.dismissDialogOnPause(dialog)) && super.dismissDialogOnPause(dialog);
    }

    @Override
    public void onRequestPermissionsResultFragment(int requestCode, String[] permissions, int[] grantResults) {
        if (imageUpdater != null) {
            imageUpdater.onRequestPermissionsResultFragment(requestCode, permissions, grantResults);
        }
    }
}
