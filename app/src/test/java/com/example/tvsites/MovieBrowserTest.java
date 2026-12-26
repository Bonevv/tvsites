package com.example.tvsites;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import java.util.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk={21,28})
public class MovieBrowserTest {
    private static final class Library implements AutoCloseable {
        final Activity activity=Robolectric.buildActivity(Activity.class).setup().get();final List<String> requests=Collections.synchronizedList(new ArrayList<>());
        final MovieBrowser.State state=new MovieBrowser.State();final List<String> opened=new ArrayList<>();MovieBrowser[] page={null};MovieStore store;int perPage=30;
        Library(){
            // One site answers: thirty films on a page, every second one with Bulgarian sound.
            store=new MovieStore(activity,()->{if(page[0]!=null)page[0].refresh();},url->{
                requests.add(url);if(!url.startsWith("https://zenoplay.to"))throw new java.io.IOException("offline");
                StringBuilder html=new StringBuilder("<a href='/genre/comedy/'>Комедия</a>");
                java.util.regex.Matcher next=java.util.regex.Pattern.compile("page/([0-9]+)").matcher(url);int number=next.find()?Integer.parseInt(next.group(1)):1;
                String kind=url.contains("/tv-shows/")?"tv-show":"movie";
                for(int i=0;i<perPage;i++){int n=(number-1)*perPage+i;html.append("<a class='media-card' href='/").append(kind).append('/').append(n).append("/'><div class='media-title'>Филм ").append(n).append("</div><span class='media-year'>").append(2020+n%5).append("</span>").append(n%2==0?"<i>БГ аудио</i>":"").append("</a>");}
                if(number<9)html.append("<a class='next' href='").append(url.replaceFirst("page/[0-9]+/$","")).append("page/").append(number+1).append("/'>Следваща</a>");
                return org.jsoup.Jsoup.parse(html.toString(),url);
            });
        }
        MovieBrowser show(){
            android.content.SharedPreferences prefs=activity.getSharedPreferences("library-test",0);
            page[0]=new MovieBrowser(activity,1,690,state,store,new MovieHistory(prefs),new MovieBrowser.Actions(){
                public void open(MovieCatalog.Movie movie,int language){opened.add(movie.title()+"/"+language);}public void hold(MovieHistory.Recent recent){}
                public void choose(String title,List<String> labels,int selected,MovieBrowser.Pick pick){}public void search(String text,MovieBrowser.Typed typed){}
            });
            activity.setContentView(page[0],new ViewGroup.LayoutParams(1600,900));settle();return page[0];
        }
        /** The titles are put in order on another thread. */
        private boolean sorting(){return org.robolectric.util.ReflectionHelpers.getField(store,"answering");}
        void settle(){
            long end=System.currentTimeMillis()+15000;int quiet=0;
            while(quiet<4 && System.currentTimeMillis()<end){org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300));try{Thread.sleep(20);}catch(InterruptedException e){return;}quiet=store.busy() || sorting()?0:quiet+1;}
        }
        @Override public void close(){store.close();activity.finish();}
    }
    private static List<TvShelf> shelves(View view){
        List<TvShelf> out=new ArrayList<>();if(view instanceof TvShelf && view.getVisibility()==View.VISIBLE)out.add((TvShelf)view);
        if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++)out.addAll(shelves(((ViewGroup)view).getChildAt(i)));return out;
    }
    private static int real(TvShelf shelf){int n=0;for(TvShelf.Card card:shelf.cards())if(card.data!=null)n++;return n;}
    private static void press(View view,int key){view.dispatchKeyEvent(new android.view.KeyEvent(0,key));view.dispatchKeyEvent(new android.view.KeyEvent(1,key));}

    @Test public void rowsAreFilledAndOnlyTheFirstOnesAreAskedFor(){
        try(Library library=new Library()){
            MovieBrowser page=library.show();List<TvShelf> rows=shelves(page);
            assertEquals(30,real(rows.get(0)));assertEquals("Виж всички",rows.get(0).cards().get(30).title);
            for(MovieCatalog.Movie movie:library.store.titles(new MovieStore.Query("",MovieCatalog.BG_AUDIO,"",1,0),0))assertTrue(movie.main().bgAudio);
            // The genres further down wait until the user goes there.
            assertFalse(library.requests.contains("https://zenoplay.to/genre/comedy/"));
            rows.get(0).requestFocusFromTouch();press(rows.get(0),android.view.KeyEvent.KEYCODE_DPAD_CENTER);assertEquals("[Филм 0/0]",library.opened.toString());
        }
    }
    @Test public void filterShowsOneGridThatGrowsAtItsEndAndKeepsThePlaceOfTheUser(){
        try(Library library=new Library()){
            library.state.language=MovieCatalog.BG_AUDIO;library.state.kind=1;MovieBrowser page=library.show();List<TvShelf> all=shelves(page);assertEquals(1,all.size());TvShelf grid=all.get(0);
            int before=real(grid);assertTrue(before>=24);for(TvShelf.Card card:grid.cards())assertTrue(((MovieCatalog.Movie)card.data).main().bgAudio);
            grid.jump(before-1);String at=grid.selection().id;grid.requestFocusFromTouch();press(grid,android.view.KeyEvent.KEYCODE_DPAD_LEFT);library.settle();
            assertTrue(real(grid)>before);assertEquals(before-2,grid.cards().indexOf(grid.selection()));assertEquals(at,grid.cards().get(before-1).id);
            library.state.query="не съществува";page=library.show();assertTrue(shelves(page).isEmpty());
        }
    }
    @Test public void yearThatIsRareOnEveryPageKeepsLoadingUntilTheScreenIsFull(){
        try(Library library=new Library()){
            library.state.kind=1;library.state.year=2021;TvShelf grid=shelves(library.show()).get(0);
            assertTrue("only "+real(grid),real(grid)>=24);for(TvShelf.Card card:grid.cards())assertEquals(2021,((MovieCatalog.Movie)card.data).year());
        }
    }
    @Test public void resolverAcceptsSignedMediaAndRejectsSegmentsAndTrailers(){
        assertTrue(MovieResolver.media("https://cdn.example/master.m3u8?token=abc"));assertTrue(MovieResolver.media("https://cdn.example/movie.mp4"));
        assertFalse(MovieResolver.media("https://cdn.example/trailer.mp4"));assertFalse(MovieResolver.media("https://cdn.example/part.ts"));assertFalse(MovieResolver.media("blob:https://example/123"));
    }
    @Test public void closingHiddenResolverRemovesItsPageAndDoesNotCallFallback(){
        Activity activity=Robolectric.buildActivity(Activity.class).setup().get();FrameLayout root=new FrameLayout(activity);activity.setContentView(root);
        MovieCatalog.Entry e=new MovieCatalog.Entry();e.provider="ZIP";e.page="https://filmizip.com/filmi/1-film.html";
        int[] callbacks={0};MovieResolver resolver=new MovieResolver(root,e,"",host->false,new MovieResolver.Callback(){public void found(MovieResolver.Stream stream){callbacks[0]++;}public void failed(){callbacks[0]++;}});
        resolver.start();assertEquals(1,root.getChildCount());resolver.close();assertEquals(0,root.getChildCount());
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(35));assertEquals(0,callbacks[0]);activity.finish();
    }
    @Test public void detectedPlaylistClosesHiddenPageAndPreservesRequestHeaders(){
        Activity activity=Robolectric.buildActivity(Activity.class).setup().get();FrameLayout root=new FrameLayout(activity);activity.setContentView(root);
        MovieCatalog.Entry e=new MovieCatalog.Entry();e.provider="ZIP";e.page="https://filmizip.com/filmi/1-film.html";
        MovieResolver.Stream[] result={null};MovieResolver resolver=new MovieResolver(root,e,"",host->false,new MovieResolver.Callback(){
            public void found(MovieResolver.Stream stream){result[0]=stream;}public void failed(){fail("Unexpected failure");}
        });
        resolver.start();android.webkit.WebView web=(android.webkit.WebView)root.getChildAt(0);
        android.webkit.WebResourceRequest request=new android.webkit.WebResourceRequest(){
            public android.net.Uri getUrl(){return android.net.Uri.parse("https://cdn.test/master.m3u8?token=signed");}
            public boolean isForMainFrame(){return false;}public boolean isRedirect(){return false;}public boolean hasGesture(){return false;}public String getMethod(){return "GET";}
            public Map<String,String> getRequestHeaders(){Map<String,String> h=new HashMap<>();h.put("Referer",e.page);h.put("Origin","https://filmizip.com");return h;}
        };
        assertNotNull(org.robolectric.Shadows.shadowOf(web).getWebViewClient().shouldInterceptRequest(web,request));
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(1100));
        assertNotNull(result[0]);assertEquals("https://filmizip.com",result[0].headers.get("Origin"));assertEquals(e.page,result[0].headers.get("Referer"));assertEquals(0,root.getChildCount());activity.finish();
    }

    @Test public void consoleDiscoveryAcceptsExtensionlessManifestAndPreservesMime(){
        Activity activity=Robolectric.buildActivity(Activity.class).setup().get();FrameLayout root=new FrameLayout(activity);activity.setContentView(root);
        MovieCatalog.Entry entry=new MovieCatalog.Entry();entry.provider="ZIP";entry.page="https://filmizip.com/filmi/test.html";
        MovieResolver.Stream[] result={null};MovieResolver resolver=new MovieResolver(root,entry,"",host->false,new MovieResolver.Callback(){public void found(MovieResolver.Stream stream){result[0]=stream;}public void failed(){fail("unexpected timeout");}});
        resolver.start();android.webkit.WebView web=(android.webkit.WebView)root.getChildAt(0);
        String json="{\"url\":\"https://cdn.test/watch?id=1\",\"mime\":\"application/vnd.apple.mpegurl\",\"page\":\"https://embed.test/player\"}";
        org.robolectric.Shadows.shadowOf(web).getWebChromeClient().onConsoleMessage(new android.webkit.ConsoleMessage(MovieResolver.MEDIA_PREFIX+json,"",1,android.webkit.ConsoleMessage.MessageLevel.LOG));
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(600));assertNotNull(result[0]);assertEquals("application/x-mpegURL",result[0].mime);assertEquals("https://embed.test/player",result[0].headers.get("Referer"));activity.finish();
    }

}
