/*
 * This is the source code of Telegram for Android v. 5.x.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.ui.Components;

import android.text.TextPaint;
import android.text.style.ClickableSpan;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.ui.ActionBar.BaseFragment;

public class ClipboardLinkSpan extends ClickableSpan {

    private final BaseFragment fragment;
    private final String url;

    public ClipboardLinkSpan(BaseFragment fragment, String url) {
        this.fragment = fragment;
        this.url = url;
    }

    @Override
    public void updateDrawState(TextPaint ds) {
        super.updateDrawState(ds);
        ds.setUnderlineText(false);
    }

    @Override
    public void onClick(View widget) {
        try {
            if (AndroidUtilities.addToClipboard(url) && BulletinFactory.canShowBulletin(fragment)) {
                BulletinFactory.createCopyLinkBulletin(fragment).show();
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
    }
}
