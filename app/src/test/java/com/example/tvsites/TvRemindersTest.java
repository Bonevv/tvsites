package com.example.tvsites;

import android.content.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class) @Config(sdk=28)
public class TvRemindersTest {
    private static final long MINUTE=60000;
    private EpgGuide.Event event(long start,String title){return new EpgGuide.Event(start,start+60*MINUTE,title,"","");}
    @Test public void reminderComesOnceAMinuteBeforeAndSurvivesARestart(){
        SharedPreferences prefs=RuntimeEnvironment.getApplication().getSharedPreferences("reminders",Context.MODE_PRIVATE);prefs.edit().clear().commit();
        long start=1000*MINUTE;TvReminders first=new TvReminders(prefs);
        first.toggle("a","bTV",event(start+30*MINUTE,"По-късно"));first.toggle("b","Нова",event(start,"Новини\tв 19"));
        TvReminders again=new TvReminders(prefs);assertEquals(2,again.list().size());assertTrue(again.has("b",start));assertFalse(again.has("a",start));
        assertNull(again.due(start-2*MINUTE));TvReminders.Item due=again.due(start-MINUTE);assertEquals("Новини в 19",due.title);assertEquals("Нова",due.channel);
        assertNull(again.due(start));assertEquals(1,new TvReminders(prefs).list().size());
    }
    @Test public void missedProgrammeIsForgottenAndASecondPressRemovesIt(){
        SharedPreferences prefs=RuntimeEnvironment.getApplication().getSharedPreferences("reminders2",Context.MODE_PRIVATE);prefs.edit().clear().commit();
        long start=1000*MINUTE;TvReminders reminders=new TvReminders(prefs);EpgGuide.Event event=event(start,"Филм");
        reminders.toggle("a","bTV",event);reminders.toggle("a","bTV",event);assertTrue(reminders.list().isEmpty());
        reminders.toggle("a","bTV",event);assertNull(reminders.due(start+30*MINUTE));assertTrue(new TvReminders(prefs).list().isEmpty());
    }
}
