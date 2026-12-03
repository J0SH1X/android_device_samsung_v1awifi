package org.n1memeline.pencommand;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Commands from KeyHandler (system_server): button, double, out, in. */
public class CommandReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String cmd = intent.getStringExtra("cmd");
        if (cmd != null) Ctl.get(context).command(cmd);
    }
}
