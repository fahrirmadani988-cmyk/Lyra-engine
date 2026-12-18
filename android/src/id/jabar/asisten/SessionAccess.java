package id.jabar.asisten;

import android.service.notification.NotificationListenerService;

/** Android requires enabled listener access for MediaSessionManager.getActiveSessions.
 * No notification callbacks, notification queries or message processing. */
public final class SessionAccess extends NotificationListenerService {
    @Override public void onListenerConnected(){ MainActivity.refresh(); }
    @Override public void onListenerDisconnected(){ MainActivity.refresh(); }
}
