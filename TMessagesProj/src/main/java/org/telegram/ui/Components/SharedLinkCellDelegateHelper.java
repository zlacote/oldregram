package org.telegram.ui.Components;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.Cells.SharedLinkCell;

/**
 * Builds the SharedLinkCell delegate used by SharedMediaLayout and FilteredSearchView.
 */
public final class SharedLinkCellDelegateHelper {

    public interface FragmentProvider {
        BaseFragment get();
    }

    public interface BoolProvider {
        boolean get();
    }

    public interface OpenUrlAction {
        void open(String url);
    }

    public interface OpenWebViewAction {
        void open(TLRPC.WebPage webPage, MessageObject message);
    }

    public static SharedLinkCell.SharedLinkCellDelegate create(final FragmentProvider fragmentProvider, final BoolProvider canPerformActions, final OpenWebViewAction openWebView, final OpenUrlAction openUrl) {
        return new SharedLinkCell.SharedLinkCellDelegate() {
            @Override
            public void needOpenWebView(TLRPC.WebPage webPage, MessageObject message) {
                openWebView.open(webPage, message);
            }

            @Override
            public boolean canPerformActions() {
                return canPerformActions.get();
            }

            @Override
            public void onLinkPress(String urlFinal, boolean longPress) {
                if (longPress) {
                    BaseFragment fragment = fragmentProvider.get();
                    BottomSheet.Builder builder = new BottomSheet.Builder(fragment.getParentActivity());
                    builder.setTitle(urlFinal);
                    builder.setItems(new CharSequence[]{LocaleController.getString("Open", R.string.Open), LocaleController.getString("Copy", R.string.Copy)}, (dialog, which) -> {
                        if (which == 0) {
                            openUrl.open(urlFinal);
                        } else if (which == 1) {
                            String url = urlFinal;
                            if (url.startsWith("mailto:")) {
                                url = url.substring(7);
                            } else if (url.startsWith("tel:")) {
                                url = url.substring(4);
                            }
                            AndroidUtilities.addToClipboard(url);
                        }
                    });
                    fragment.showDialog(builder.create());
                } else {
                    openUrl.open(urlFinal);
                }
            }
        };
    }
}
