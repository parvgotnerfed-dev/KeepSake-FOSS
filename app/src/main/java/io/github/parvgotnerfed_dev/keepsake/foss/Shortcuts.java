package io.github.parvgotnerfed_dev.keepsake.foss;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;

/** No journal or task data is ever sent to the launcher. */
public abstract class Shortcuts extends AppWidgetProvider {
    protected abstract String target();
    protected abstract int layout();
    @Override public void onUpdate(Context context,AppWidgetManager manager,int[] ids){
        for(int id:ids){
            Intent open=new Intent(context,MainActivity.class).setAction(context.getPackageName()+"."+target())
                .putExtra("widget",target()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
            RemoteViews views=new RemoteViews(context.getPackageName(),layout());
            views.setOnClickPendingIntent(R.id.widget,PendingIntent.getActivity(context,id,open,
                PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
            manager.updateAppWidget(id,views);
        }
    }
    public static final class Journal extends Shortcuts {
        protected String target(){return "journal";}
        protected int layout(){return R.layout.widget_journal;}
    }
    public static final class Todo extends Shortcuts {
        protected String target(){return "todo";}
        protected int layout(){return R.layout.widget_todo;}
    }
    public static final class Milestone extends Shortcuts {
        protected String target(){return "milestone";}
        protected int layout(){return R.layout.widget_milestone;}
    }
}
