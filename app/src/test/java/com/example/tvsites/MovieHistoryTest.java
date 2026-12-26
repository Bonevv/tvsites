package com.example.tvsites;
import android.content.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import java.util.*;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=28)
public class MovieHistoryTest {
    private MovieCatalog.Movie series(){
        MovieCatalog.Movie m=new MovieCatalog.Movie();for(String provider:new String[]{"NINE","ZENO"}){
            MovieCatalog.Entry e=new MovieCatalog.Entry();e.provider=provider;e.page="https://"+provider+"/show";e.title="Пример Сезон 2";e.original="Example Season 2";e.series=true;
            for(int n=1;n<=2;n++)e.episodes.add(new MovieCatalog.Episode("Епизод "+n,e.page+"#episode="+n,"",2,n));m.sources.add(e);
        }return m;
    }
    @Test public void progressSurvivesRestartAndIsSharedAcrossEpisodeSourcesButNotOtherEpisodes(){
        SharedPreferences prefs=RuntimeEnvironment.getApplication().getSharedPreferences("history-test",Context.MODE_PRIVATE);prefs.edit().clear().commit();
        MovieHistory history=new MovieHistory(prefs);MovieCatalog.Movie series=series();List<MovieEpisodes.Choice> choices=MovieEpisodes.choices(series,0);
        history.save(choices.get(0).movie,125000,3000000,false);MovieHistory reloaded=new MovieHistory(prefs);
        assertEquals(125000,reloaded.position(choices.get(0).movie));assertEquals(0,reloaded.position(choices.get(1).movie));assertEquals(2,reloaded.last(series).optInt("season"));assertFalse(reloaded.watched(choices.get(0).movie));
        reloaded.save(choices.get(0).movie,5400000,5400000,true);assertTrue(reloaded.watched(choices.get(0).movie));assertEquals(0,reloaded.position(choices.get(0).movie));assertTrue(reloaded.last(series).optBoolean("ended"));
    }
    @Test public void workingSourceIsTriedFirstForThatEpisodeAndThenForTheSeries(){
        SharedPreferences prefs=RuntimeEnvironment.getApplication().getSharedPreferences("source-test",Context.MODE_PRIVATE);prefs.edit().clear().commit();MovieHistory history=new MovieHistory(prefs);
        List<MovieEpisodes.Choice> episodes=MovieEpisodes.choices(series(),0);MovieCatalog.Movie first=episodes.get(0).movie,next=episodes.get(1).movie;
        history.succeeded(first,first.sources.get(1));assertEquals("ZENO",history.preferred(first,first.sources).get(0).provider);assertEquals("ZENO",history.preferred(next,next.sources).get(0).provider);assertEquals("NINE",first.sources.get(0).provider);
        assertEquals(1,history.preferred(first,Collections.singletonList(first.sources.get(0))).size());
    }
    @Test public void unfinishedTitlesAreListedNewestFirstAndAFinishedFilmDisappears(){
        SharedPreferences prefs=RuntimeEnvironment.getApplication().getSharedPreferences("recent-test",Context.MODE_PRIVATE);prefs.edit().clear().commit();MovieHistory history=new MovieHistory(prefs);
        MovieCatalog.Movie film=new MovieCatalog.Movie();MovieCatalog.Entry e=new MovieCatalog.Entry();e.provider="ZENO";e.page="https://zenoplay.to/movie/one/";e.title="Един филм";e.year=2024;e.poster="https://zenoplay.to/one.jpg";film.sources.add(e);
        history.save(film,10000,6000000,false);assertTrue(history.recent().isEmpty()); // a few seconds are not watching
        history.save(film,1500000,6000000,false);MovieEpisodes.Choice episode=MovieEpisodes.choices(series(),0).get(1);history.save(episode.movie,600000,2400000,false);
        List<MovieHistory.Recent> list=new MovieHistory(prefs).recent();assertEquals(2,list.size());assertTrue(list.get(0).movie.main().series);assertEquals("С2 Е2  ·  остават 30 мин",list.get(0).label());
        assertEquals("Един филм",list.get(1).movie.title());assertEquals(0.25f,list.get(1).part(),0.001f);assertEquals("https://zenoplay.to/one.jpg",list.get(1).movie.poster());
        history.save(film,3000000,6000000,false);assertEquals("Един филм",history.recent().get(0).movie.title());assertEquals(2,history.recent().size());
        history.save(film,6000000,6000000,true);history.save(episode.movie,2400000,2400000,true);list=history.recent();assertEquals(1,list.size());assertEquals("С2 Е2  ·  гледан",list.get(0).label());
        history.forget(list.get(0).movie);assertTrue(history.recent().isEmpty());
    }
}
