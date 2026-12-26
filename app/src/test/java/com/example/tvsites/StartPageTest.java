package com.example.tvsites;

import static org.junit.Assert.*;

import android.content.Context;
import android.os.Looper;
import android.view.*;
import android.widget.TextView;
import java.io.IOException;
import java.net.*;
import java.time.Duration;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

/** The start page is filled before its window is visible: at every start and when the user comes back from the launcher. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk={21,28}, qualifiers="w960dp-h540dp-land-television-xhdpi")
public class StartPageTest {
    private ProxySelector before;
    @Before public void withoutNetwork(){
        before=ProxySelector.getDefault();
        ProxySelector.setDefault(new ProxySelector(){
            @Override public List<Proxy> select(URI uri){return Collections.singletonList(new Proxy(Proxy.Type.HTTP,new InetSocketAddress("127.0.0.1",9)));}
            @Override public void connectFailed(URI uri,SocketAddress address,IOException e){}
        });
    }
    @After public void networkAgain(){ProxySelector.setDefault(before);}

    private static void idle(int milliseconds){Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(milliseconds));}
    private static <T extends View> T find(View view,Class<T> type){
        if(type.isInstance(view))return type.cast(view);
        if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++){T found=find(((ViewGroup)view).getChildAt(i),type);if(found!=null)return found;}
        return null;
    }
    private static void complete(MainActivity app,String title){
        View window=app.getWindow().getDecorView();TvHero hero=find(window,TvHero.class);assertNotNull(hero);
        ArrayList<View> found=new ArrayList<>();hero.findViewsWithText(found,title,View.FIND_VIEWS_WITH_TEXT);
        assertFalse("the big card shows "+title,found.isEmpty());
        assertEquals("the page is at its top",0,find(window,TvPage.class).getScrollY());
        assertTrue("its button is chosen",window.findFocus() instanceof TextView && window.findFocus().getParent().getParent().getParent()==hero);
    }
    private static void launcherAndBack(ActivityController<MainActivity> app){
        View window=app.get().getWindow().getDecorView();
        app.pause().stop();window.setVisibility(View.INVISIBLE);idle(500);
        app.restart().start().resume();window.setVisibility(View.VISIBLE);idle(500); // the window becomes visible after onResume
    }

    @Test public void lastChannelIsThereAtOnceAndAfterTheLauncher(){
        Context context=RuntimeEnvironment.getApplication();
        context.getSharedPreferences("tvsites",0).edit().putString("tvchans","[{\"i\":\"one\",\"n\":\"Пробен канал\",\"t\":5,\"s\":[{\"a\":\"example.org\",\"p\":\"https://example.org/one\"}]}]").putBoolean("tvfav:one",true).commit();
        ActivityController<MainActivity> app=Robolectric.buildActivity(MainActivity.class).setup();idle(500);
        complete(app.get(),"Пробен канал");
        launcherAndBack(app);complete(app.get(),"Пробен канал");
        app.pause().stop().destroy();
    }
    @Test public void withoutChannelsItOffersToAddThem(){
        ActivityController<MainActivity> app=Robolectric.buildActivity(MainActivity.class).setup();idle(500);
        complete(app.get(),"Добави каналите си");
        launcherAndBack(app);complete(app.get(),"Добави каналите си");
        app.pause().stop().destroy();
    }
}
