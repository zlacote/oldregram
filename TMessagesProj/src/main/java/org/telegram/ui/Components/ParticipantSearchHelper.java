package org.telegram.ui.Components;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;

/**
 * Shared participant name/username search used by SharedMediaLayout and GroupVoipInviteAlert.
 */
final class ParticipantSearchHelper {

    interface UserFilter {
        boolean shouldSkip(TLRPC.User user);
    }

    interface Callback {
        void onResult(ArrayList<CharSequence> resultArrayNames, ArrayList<TLObject> resultArray2);
    }

    static void searchParticipants(final String query, final ArrayList<TLObject> participantsCopy, final MessagesController messagesController, final UserFilter userFilter, final Callback callback) {
        Utilities.searchQueue.postRunnable(() -> {
            String search1 = query.trim().toLowerCase();
            if (search1.length() == 0) {
                callback.onResult(new ArrayList<>(), new ArrayList<>());
                return;
            }
            String search2 = LocaleController.getInstance().getTranslitString(search1);
            if (search1.equals(search2) || search2.length() == 0) {
                search2 = null;
            }
            String[] search = new String[1 + (search2 != null ? 1 : 0)];
            search[0] = search1;
            if (search2 != null) {
                search[1] = search2;
            }
            ArrayList<CharSequence> resultArrayNames = new ArrayList<>();
            ArrayList<TLObject> resultArray2 = new ArrayList<>();

            for (int a = 0, N = participantsCopy.size(); a < N; a++) {
                long userId;
                TLObject o = participantsCopy.get(a);
                if (o instanceof TLRPC.ChatParticipant) {
                    userId = ((TLRPC.ChatParticipant) o).user_id;
                } else if (o instanceof TLRPC.ChannelParticipant) {
                    userId = MessageObject.getPeerId(((TLRPC.ChannelParticipant) o).peer);
                } else {
                    continue;
                }
                TLRPC.User user = messagesController.getUser(userId);
                if (user == null || userFilter.shouldSkip(user)) {
                    continue;
                }

                String name = UserObject.getUserName(user).toLowerCase();
                String tName = LocaleController.getInstance().getTranslitString(name);
                if (name.equals(tName)) {
                    tName = null;
                }

                int found = 0;
                String username;
                for (String q : search) {
                    if (name.startsWith(q) || name.contains(" " + q) || tName != null && (tName.startsWith(q) || tName.contains(" " + q))) {
                        found = 1;
                    } else if ((username = UserObject.getPublicUsername(user)) != null && username.startsWith(q)) {
                        found = 2;
                    }

                    if (found != 0) {
                        if (found == 1) {
                            resultArrayNames.add(AndroidUtilities.generateSearchName(user.first_name, user.last_name, q));
                        } else {
                            resultArrayNames.add(AndroidUtilities.generateSearchName("@" + UserObject.getPublicUsername(user), null, "@" + q));
                        }
                        resultArray2.add(o);
                        break;
                    }
                }
            }
            callback.onResult(resultArrayNames, resultArray2);
        });
    }
}
