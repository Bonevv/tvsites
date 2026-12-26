package com.example.tvsites;

import android.content.SharedPreferences;
import org.json.*;
import java.util.*;

/** Progress is shared by equivalent episode versions, while player URLs remain in the catalogue. */
final class MovieHistory {
    private final SharedPreferences prefs;
    MovieHistory(SharedPreferences prefs){this.prefs=prefs;}
    private Set<String> aliases(MovieCatalog.Movie movie){
        Set<String> out=new LinkedHashSet<>();
        for(MovieCatalog.Entry e:movie.sources){out.add("page:"+e.page);
            if(e.series)for(String title:new String[]{e.title,e.original}){String base=MovieEpisodes.baseTitle(title);if(!base.isEmpty())out.add("series:"+base);}
        }return out;
    }
    private Set<String> keys(MovieCatalog.Movie movie){
        Set<String> out=new LinkedHashSet<>();for(String alias:aliases(movie.parent==null?movie:movie.parent))out.add(alias+(movie.parent==null?"":":"+movie.episodeKey));return out;
    }
    long position(MovieCatalog.Movie movie){
        long position=0;for(String key:keys(movie))position=Math.max(position,prefs.getLong("movie:progress:"+key,0));
        for(MovieCatalog.Entry e:movie.sources)position=Math.max(position,prefs.getLong("movie:pos:"+e.page,0));return position;
    }
    boolean watched(MovieCatalog.Movie movie){for(String key:keys(movie))if(prefs.getBoolean("movie:watched:"+key,false))return true;return false;}
    /** A title that was being watched, as one card on the page. */
    static final class Recent {
        final MovieCatalog.Movie movie;final int season,number;final long position,duration;final boolean ended;
        private Recent(JSONObject o){
            movie=new MovieCatalog.Movie();movie.sources.add(MovieStore.decodeEntry(o.optJSONObject("title")));
            season=o.optInt("season",-1);number=o.optInt("number");position=o.optLong("position");duration=o.optLong("duration");ended=o.optBoolean("ended");
        }
        float part(){return ended?1f:duration<=0?0.04f:Math.max(0.04f,Math.min(1f,position/(float)duration));}
        String label(){
            String episode=!movie.main().series?"":season>0 && number>0?"С"+season+" Е"+number:number>0?"Епизод "+number:"";
            String left=ended?"гледан":duration>position?TvTheme.left(duration-position):"спрян на "+position/60000+" мин";
            return episode.isEmpty()?left:episode+"  ·  "+left;
        }
    }
    private static final String RECENT="movie:recent";
    static final int RECENT_MAX=12;
    /** Newest first. A finished film is not here; a series stays with its last episode. */
    List<Recent> recent(){
        List<Recent> out=new ArrayList<>();JSONArray list=stored();
        for(int i=0;i<list.length();i++){JSONObject o=list.optJSONObject(i);if(o!=null && o.optJSONObject("title")!=null)out.add(new Recent(o));}
        return out;
    }
    void forget(MovieCatalog.Movie movie){prefs.edit().putString(RECENT,without(movie).toString()).apply();}
    private JSONArray stored(){try{return new JSONArray(prefs.getString(RECENT,"[]"));}catch(JSONException e){return new JSONArray();}}
    private JSONArray without(MovieCatalog.Movie movie){
        JSONArray list=stored(),out=new JSONArray();
        for(int i=0;i<list.length();i++){
            JSONObject o=list.optJSONObject(i);if(o==null || o.optJSONObject("title")==null)continue;
            MovieCatalog.Entry old=MovieStore.decodeEntry(o.optJSONObject("title"));boolean same=false;
            for(MovieCatalog.Entry e:movie.sources)same|=MovieCatalog.same(old,e);
            if(!same)out.put(o);
        }
        return out;
    }
    private String recent(MovieCatalog.Movie movie,long position,long duration,boolean ended){
        MovieCatalog.Movie title=movie.parent==null?movie:movie.parent;JSONArray old=without(title),list=new JSONArray();
        if(movie.parent!=null || !ended)try{
            MovieCatalog.Entry e=title.main().copy(false);e.poster=title.poster();e.year=title.year();e.description="";
            list.put(new JSONObject().put("title",MovieStore.encodeEntry(e)).put("season",movie.season).put("number",movie.episodeNumber).put("position",position).put("duration",duration).put("ended",ended));
        }catch(JSONException ignored){}
        for(int i=0;i<old.length() && list.length()<RECENT_MAX;i++)list.put(old.opt(i));
        return list.toString();
    }
    void save(MovieCatalog.Movie movie,long position,long duration,boolean ended){
        SharedPreferences.Editor edit=prefs.edit();
        if(position>=30000 || ended)edit.putString(RECENT,recent(movie,position,duration,ended));
        for(String key:keys(movie)){edit.putLong("movie:progress:"+key,ended?0:position);if(ended)edit.putBoolean("movie:watched:"+key,true);else if(position>=30000)edit.putBoolean("movie:watched:"+key,false);}
        for(MovieCatalog.Entry e:movie.sources)edit.putLong("movie:pos:"+e.page,ended?0:position);
        if(movie.parent!=null && (position>=1000 || ended))try{
            JSONObject last=new JSONObject().put("season",movie.season).put("number",movie.episodeNumber).put("key",movie.episodeKey).put("ended",ended).put("at",System.currentTimeMillis());
            for(String alias:aliases(movie.parent))edit.putString("movie:last:"+alias,last.toString());
        }catch(JSONException ignored){}edit.apply();
    }
    JSONObject last(MovieCatalog.Movie series){
        JSONObject latest=null;for(String alias:aliases(series))try{
            JSONObject value=new JSONObject(prefs.getString("movie:last:"+alias,"{}"));if(value.has("key") && (latest==null || value.optLong("at")>latest.optLong("at")))latest=value;
        }catch(JSONException ignored){}return latest;
    }
    List<MovieCatalog.Entry> preferred(MovieCatalog.Movie movie,List<MovieCatalog.Entry> plan){
        String provider="";for(String key:keys(movie)){provider=prefs.getString("movie:source:"+key,"");if(!provider.isEmpty())break;}
        if(provider.isEmpty() && movie.parent!=null)for(String key:aliases(movie.parent)){provider=prefs.getString("movie:source:"+key,"");if(!provider.isEmpty())break;}
        List<MovieCatalog.Entry> out=new ArrayList<>(plan);final String first=provider;out.sort(Comparator.comparingInt(e->e.provider.equals(first)?0:1));return out;
    }
    void succeeded(MovieCatalog.Movie movie,MovieCatalog.Entry source){
        SharedPreferences.Editor edit=prefs.edit();for(String key:keys(movie))edit.putString("movie:source:"+key,source.provider);
        // A newly opened episode also benefits from the working source of its series.
        if(movie.parent!=null)for(String key:aliases(movie.parent))edit.putString("movie:source:"+key,source.provider);edit.apply();
    }
}
