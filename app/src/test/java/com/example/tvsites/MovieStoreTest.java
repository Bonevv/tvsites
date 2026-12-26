package com.example.tvsites;

import android.app.Application;
import org.jsoup.Jsoup;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import java.io.IOException;
import java.util.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=28)
public class MovieStoreTest {
    private void finished(MovieStore store)throws Exception{long end=System.currentTimeMillis()+15000;while(store.busy() && System.currentTimeMillis()<end)Thread.sleep(10);assertFalse("request did not finish",store.busy());}
    private String page(String prefix,int count,String next){StringBuilder html=new StringBuilder("<a href='/genre/comedy/'>Комедия</a>");
        for(int i=0;i<count;i++)html.append("<a class='media-card' href='/movie/").append(prefix).append(i).append("/'><div class='media-title'>").append(prefix).append(i).append("</div><span class='media-year'>2020</span></a>");
        if(!next.isEmpty())html.append("<a class='next' href='").append(next).append("'>Следваща</a>");return html.toString();}
    private static final MovieStore.Query COMEDY=new MovieStore.Query("",0,"Комедия",0,0);
    private MovieStore store(List<String> requests,int perPage){
        Application context=RuntimeEnvironment.getApplication();
        return new MovieStore(context,()->{},url->{requests.add(url);if(!url.startsWith("https://zenoplay.to"))throw new IOException("offline provider");
            String body=url.endsWith("/movies/")?"<a href='/genre/comedy/'>Комедия</a>":url.contains("/page/2/")?page("second",perPage,""):page("first",perPage,"/genre/comedy/page/2/");return Jsoup.parse(body,url);});
    }
    @Test public void genreFetchesRemoteCategoryAndNextPageAppendsInOrder()throws Exception{
        List<String> requests=Collections.synchronizedList(new ArrayList<>());MovieStore store=store(requests,30);
        try {
            store.request(COMEDY,false);finished(store);List<MovieCatalog.Movie> titles=store.titles(COMEDY,0);assertEquals(30,titles.size());assertTrue(requests.contains("https://zenoplay.to/genre/comedy/"));assertTrue(store.hasMore(COMEDY));
            assertEquals("first0",titles.get(0).title());assertTrue(titles.get(0).genres().contains("Комедия"));assertFalse(store.stale(COMEDY));
            assertEquals("Не отговаря: Всички филми, FilmiFen, Filmi9, FilmiZip, FilmiZT",store.status());
            store.request(COMEDY,true);finished(store);titles=store.titles(COMEDY,0);assertEquals(60,titles.size());assertEquals("first0",titles.get(0).title());assertEquals("second0",titles.get(30).title());assertFalse(store.hasMore(COMEDY));
        } finally {store.close();}
    }
    /** The store writes its file in the background. */
    private static boolean whole(java.io.File file)throws IOException{return file.exists() && new String(java.nio.file.Files.readAllBytes(file.toPath()),"UTF-8").endsWith("]}");}
    @Test public void shortFirstPageIsFollowedByTheNextOneAndSurvivesARestart()throws Exception{
        List<String> requests=Collections.synchronizedList(new ArrayList<>());MovieStore store=store(requests,20);
        store.request(COMEDY,false);finished(store);assertEquals(40,store.titles(COMEDY,0).size());store.close();
        java.io.File saved=new java.io.File(RuntimeEnvironment.getApplication().getFilesDir(),"movies-v1.json");long end=System.currentTimeMillis()+15000;while(!whole(saved) && System.currentTimeMillis()<end)Thread.sleep(10);
        requests.clear();MovieStore again=store(requests,20);
        try{
            end=System.currentTimeMillis()+15000;while(again.stale(COMEDY) && System.currentTimeMillis()<end)Thread.sleep(10);
            List<MovieCatalog.Movie> titles=again.titles(COMEDY,0);assertEquals(40,titles.size());assertEquals("first0",titles.get(0).title());assertEquals("second19",titles.get(39).title());
            assertFalse(again.stale(COMEDY));assertFalse(again.hasMore(COMEDY));again.prepare(Collections.singletonList(COMEDY));assertTrue(requests.isEmpty());
        }finally{again.close();}
    }
    @Test public void slowSiteDoesNotHoldUpTheOthers()throws Exception{
        java.util.concurrent.CountDownLatch slow=new java.util.concurrent.CountDownLatch(1);MovieStore.Query films=new MovieStore.Query("",0,"",1,0);
        MovieStore store=new MovieStore(RuntimeEnvironment.getApplication(),()->{},url->{
            if(url.startsWith("https://filmizip.com"))try{slow.await();}catch(InterruptedException e){throw new IOException(e);}
            if(!url.startsWith("https://zenoplay.to"))throw new IOException("offline");return Jsoup.parse(page("first",20,""),url);});
        try{
            store.request(films,false);long end=System.currentTimeMillis()+15000;while(store.titles(films,0).isEmpty() && System.currentTimeMillis()<end)Thread.sleep(10);
            assertEquals(20,store.titles(films,0).size());assertTrue(store.busy());slow.countDown();finished(store);
        }finally{slow.countDown();store.close();}
    }
    @Test public void upperRowsComeFirstAndTheNewestCallIsAnswered()throws Exception{
        List<String> requests=Collections.synchronizedList(new ArrayList<>());MovieStore store=store(requests,30);
        try{
            store.request(COMEDY,false);finished(store);
            List<MovieStore.Query> rows=new ArrayList<>();for(int i=0;i<5;i++)rows.add(COMEDY);
            List<Integer> older=new ArrayList<>(),newer=new ArrayList<>();
            // The catalogue changes again and again while the rows are being filled.
            for(int i=0;i<40;i++)store.show(rows,10,0,answers->older.add(answers.size()));
            store.show(rows,10,0,answers->{newer.add(answers.size());for(MovieStore.Answer one:answers)assertEquals(10,one.titles.size());});
            long end=System.currentTimeMillis()+15000;while((newer.isEmpty() || newer.get(newer.size()-1)<5) && System.currentTimeMillis()<end){Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();Thread.sleep(5);}
            assertEquals(Arrays.asList(3,5),newer);assertEquals("an answer that has begun is finished",0,older.size()%2);
        }finally{store.close();}
    }
    @Test public void seasonSelectionFetchesOnlyTheSelectedSeasonAndKeepsEpisodeDestinations()throws Exception{
        Application context=RuntimeEnvironment.getApplication();new java.io.File(context.getFilesDir(),"movies-v1.json").delete();List<String> requests=Collections.synchronizedList(new ArrayList<>());
        MovieCatalog.Movie series=new MovieCatalog.Movie();MovieCatalog.Entry source=new MovieCatalog.Entry();source.provider="ZIP";source.series=true;source.title="Example";source.page="https://filmizip.com/seriali/2-example.html";
        source.seasons.add(new MovieCatalog.SeasonLink(1,"https://filmizip.com/seriali/1-example.html",false));source.seasons.add(new MovieCatalog.SeasonLink(3,"https://filmizip.com/seriali/3-example.html",false));series.sources.add(source);
        MovieStore store=new MovieStore(context,()->{},url->{requests.add(url);return Jsoup.parse("<h1>Example</h1><span data-tv_link='1'>01</span><span data-tv_link='2'>02</span>",url);});
        MovieCatalog.Movie[] updated={null};
        try{
            store.seasonDetails(series,1,movie->updated[0]=movie);long deadline=System.currentTimeMillis()+15000;
            while(updated[0]==null && System.currentTimeMillis()<deadline){Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();Thread.sleep(10);}
            assertNotNull(updated[0]);assertEquals(Collections.singletonList("https://filmizip.com/seriali/1-example.html"),requests);
            assertEquals(2,updated[0].main().episodes.size());assertEquals(1,updated[0].main().episodes.get(0).season);assertTrue(updated[0].main().episodes.get(0).page.startsWith("https://filmizip.com/seriali/1-example.html#"));
        }finally{store.close();}
    }
}
