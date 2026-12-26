package com.example.tvsites;

import static org.junit.Assert.*;

import android.app.Activity;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.ArrayList;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;

/** Where the arrows of the remote control lead: along a row, between the rows, up to the bar and out of the details. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk={21,28}, qualifiers="w960dp-h540dp-land-television-xhdpi")
public class ArrowKeysTest {
    private static final int ALL=ViewGroup.LayoutParams.MATCH_PARENT, OWN=ViewGroup.LayoutParams.WRAP_CONTENT;
    private Activity activity;
    private LinearLayout buttons;
    private TextView first, last;
    private TvShelf upper, lower;
    private AppNavigation bar;

    @Before public void page(){
        activity=Robolectric.buildActivity(Activity.class).setup().get();
        LinearLayout page=new LinearLayout(activity);page.setOrientation(LinearLayout.VERTICAL);
        buttons=TvTheme.buttons(activity);page.addView(buttons,new LinearLayout.LayoutParams(OWN,OWN));
        first=TvTheme.button(activity,1f,"▶  Гледай",true,()->{});buttons.addView(first,new LinearLayout.LayoutParams(300,60));
        last=TvTheme.button(activity,1f,"Програма",false,()->{});buttons.addView(last,new LinearLayout.LayoutParams(300,60));
        upper=shelf(30);page.addView(upper);lower=shelf(3);page.addView(lower);
        FrameLayout root=new FrameLayout(activity);
        FrameLayout.LayoutParams below=new FrameLayout.LayoutParams(ALL,ALL);below.topMargin=200;root.addView(page,below);
        bar=new AppNavigation(activity,1f,section->{});root.addView(bar,new FrameLayout.LayoutParams(ALL,ALL));
        activity.setContentView(root);idle();
    }
    private TvShelf shelf(int count){
        TvShelf shelf=new TvShelf(activity,1f,"Ред",200,100,1,(canvas,edges,radius,card,row)->{},card->{});
        ArrayList<TvShelf.Card> cards=new ArrayList<>();for(int i=0;i<count;i++)cards.add(new TvShelf.Card("card"+i,"Карта "+i,""));
        shelf.setCards(cards);return shelf;
    }
    private static void idle(){Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(300));}
    private View focus(){return activity.getWindow().getDecorView().findFocus();}
    private void key(int code){
        activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,code));activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,code));idle();
    }

    @Test public void leftAndRightStayInTheRowOfButtons(){
        assertFalse("signs from another font move no button",buttons.isBaselineAligned());
        last.requestFocus();
        assertSame(first,last.focusSearch(View.FOCUS_LEFT));
        assertNull(last.focusSearch(View.FOCUS_RIGHT));
        assertNull(first.focusSearch(View.FOCUS_LEFT));
    }
    @Test public void rowIsFoundHoweverFarItIsScrolled(){
        upper.jump(29);lower.requestFocus();
        assertSame(upper,lower.focusSearch(View.FOCUS_UP));
        lower.jump(0);upper.requestFocus();
        assertSame(lower,upper.focusSearch(View.FOCUS_DOWN));
    }
    @Test public void onlyUpLeadsToTheBar(){
        first.requestFocus();
        View tab=first.focusSearch(View.FOCUS_UP);
        assertFalse(tab.requestFocus(View.FOCUS_RIGHT,null));assertTrue(first.isFocused());
        assertTrue(tab.requestFocus(View.FOCUS_UP,null));assertTrue(bar.hasFocus());
        View open=focus(), next=open.focusSearch(View.FOCUS_RIGHT);
        assertTrue("inside the bar they work",next!=open && next.requestFocus(View.FOCUS_RIGHT,null) && next.isFocused());
    }
    @Test public void detailsLeadBackToTheSameChannel(){
        ArrayList<String> calls=new ArrayList<>();
        TvGuidePanel panel=new TvGuidePanel(activity,1f,(TvGuidePanel.Actions)Proxy.newProxyInstance(getClass().getClassLoader(),new Class<?>[]{TvGuidePanel.Actions.class},
                (proxy,method,values)->{if(!method.getName().equals("logo"))calls.add(method.getName());return null;}),false);
        ArrayList<TvGuidePanel.Channel> channels=new ArrayList<>();for(int i=1;i<=3;i++)channels.add(new TvGuidePanel.Channel("c"+i,"Канал "+i,false,i));
        activity.setContentView(panel);panel.setChannels(channels,"c3");idle();panel.focusChannels();idle();
        key(KeyEvent.KEYCODE_DPAD_DOWN);
        assertTrue("nothing is below the last channel",focus() instanceof ListView);
        key(KeyEvent.KEYCODE_DPAD_RIGHT);
        TextView watch=(TextView)focus();assertEquals("▶  Гледай",watch.getText().toString());
        assertTrue(calls.isEmpty());
        key(KeyEvent.KEYCODE_DPAD_UP);assertEquals("above it are the filters",1,calls.size());assertEquals("menu",calls.get(0));
        View favourite=((ViewGroup)((ViewGroup)watch.getParent()).getChildAt(((ViewGroup)watch.getParent()).indexOfChild(watch)+1)).getChildAt(0), guide=((ViewGroup)favourite.getParent()).getChildAt(1);
        guide.requestFocus();assertSame(favourite,guide.focusSearch(View.FOCUS_LEFT));
        favourite.requestFocus();key(KeyEvent.KEYCODE_DPAD_LEFT);
        assertTrue(focus() instanceof ListView);assertEquals("c3",panel.selection());
    }
}
