package com.example.tvsites;

import android.content.*;
import java.nio.charset.*;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class) @Config(sdk=28)
public class RadioStationTest {
    private static SharedPreferences prefs(String name){
        SharedPreferences prefs=RuntimeEnvironment.getApplication().getSharedPreferences(name,Context.MODE_PRIVATE);prefs.edit().clear().commit();return prefs;
    }
    private static RadioStation station(String id){for(RadioStation s:RadioStation.ALL)if(s.id.equals(id))return s;throw new AssertionError(id);}

    @Test public void everyStationIsThereOnceWithAnAddressAndAGenre(){
        Set<String> ids=new HashSet<>(),names=new HashSet<>(),streams=new HashSet<>();
        for(RadioStation s:RadioStation.ALL){
            assertTrue(s.id,ids.add(s.id));assertTrue(s.name,names.add(s.name));assertFalse(s.name,s.streams.isEmpty());
            for(String address:s.streams)assertTrue(address,address.matches("https?://[^\\s]+")&&streams.add(address));
            assertTrue(s.name,Arrays.asList(RadioStation.GENRES).contains(s.genre)&&!RadioStation.OWN.equals(s.genre));
            assertTrue(s.website,s.website.startsWith("http"));
        }
        for(String old:new String[]{"bg","city","nova","veronika","novanews","radio1","radio1rock","sofia"})assertTrue("favourites and own addresses are kept by id: "+old,ids.contains(old));
        assertEquals("Авторадио",station("avtoradio").name);
    }
    @Test public void songIsCleanedAndOldCyrillicBecomesReadable(){
        RadioStation bg=station("bg");
        assertEquals("Лили Иванова – Ветрове",bg.song("  Лили  Иванова - Ветрове - "));
        assertEquals("Лили Иванова – Ветрове",bg.song(new String("Лили Иванова - Ветрове".getBytes(Charset.forName("windows-1251")),StandardCharsets.ISO_8859_1)));
        assertEquals("Beyoncé – Déjà Vu",bg.song("Beyoncé - Déjà Vu"));
        for(String nothing:new String[]{null,""," - ","https://www.bgradio.bg","БГ радио","Unknown - Unknown"})assertEquals("",bg.song(nothing));
        assertTrue(bg.song(new String(new char[300]).replace('\0','а')).length()<=141);
    }
    @Test public void addressOfTheUserComesFirstAndTheOthersStay(){
        SharedPreferences prefs=prefs("radioAddress");RadioStation s=station("avtoradio");
        assertEquals(s.streams,s.addresses(prefs));
        prefs.edit().putString("radio:avtoradio","https://radio.example.org/live").commit();
        assertEquals("https://radio.example.org/live",s.addresses(prefs).get(0));assertTrue(s.addresses(prefs).containsAll(s.streams));
        prefs.edit().putString("radio:avtoradio",s.streams.get(1)).commit();
        assertEquals(Arrays.asList(s.streams.get(1),s.streams.get(0)),s.addresses(prefs));
    }
    @Test public void ownStationsAreKeptOnceAndCanBeRemoved(){
        SharedPreferences prefs=prefs("radioOwn");
        RadioStation mine=RadioStation.add(prefs,"Моето радио","https://radio.example.org/mine","");
        assertEquals(mine.id,RadioStation.add(prefs,"Друго име","https://radio.example.org/mine","").id);
        RadioStation second=RadioStation.add(prefs,"Второ","https://radio.example.org/second","https://example.org");
        assertEquals(2,RadioStation.own(prefs).size());assertEquals(RadioStation.OWN,mine.genre);assertNotEquals(mine.id,second.id);
        prefs.edit().putBoolean("radiofav:"+second.id,true).putBoolean("radiofav:jazz",true).commit();
        List<RadioStation> queue=RadioStation.queue(prefs);
        assertEquals(second.id,queue.get(0).id);assertEquals("jazz",queue.get(1).id);assertEquals(mine.id,queue.get(2).id);assertEquals(RadioStation.ALL.size()+2,queue.size());
        RadioStation.remove(prefs,second);
        assertEquals(1,RadioStation.own(prefs).size());assertFalse(RadioStation.favourite(prefs,second.id));
        prefs.edit().putString("radioOwn","{damaged").commit();assertTrue(RadioStation.own(prefs).isEmpty());
    }
    @Test public void listsLeadToTheirFirstStream(){
        assertEquals("http://radio.example.org:8000/a",RadioStation.firstAddress("[playlist]\r\nNumberOfEntries=2\r\nFile1=http://radio.example.org:8000/a\r\nTitle1=A\r\nFile2=http://radio.example.org:8000/b"));
        assertEquals("https://radio.example.org/live.aac",RadioStation.firstAddress("#EXTM3U\n#EXTINF:-1,Radio\nhttps://radio.example.org/live.aac\n"));
        assertNull(RadioStation.firstAddress("<html>not found</html>"));
        assertTrue(RadioStation.isList("https://radio.example.org/listen.PLS?sid=1"));assertTrue(RadioStation.isList("https://radio.example.org/a.m3u"));assertFalse(RadioStation.isList("https://radio.example.org/a.m3u8"));
    }
    @Test public void bulgarianStationsAreFoundFirstAndEachNameOnce()throws Exception{
        List<RadioStation> found=RadioStation.found("[{\"name\":\"Radio One\",\"country\":\"France\",\"countrycode\":\"FR\",\"url_resolved\":\"https://fr.example.org/one\"},"
            +"{\"name\":\" Радио  Едно \",\"country\":\"Bulgaria\",\"countrycode\":\"BG\",\"url_resolved\":\"\",\"url\":\"http://bg.example.org/one\",\"homepage\":\"https://example.org\"},"
            +"{\"name\":\"RADIO ONE\",\"countrycode\":\"FR\",\"url_resolved\":\"https://fr.example.org/two\"},{\"name\":\"\",\"url_resolved\":\"https://example.org\"},{\"name\":\"No address\",\"url_resolved\":\"\"}]");
        assertEquals(2,found.size());assertEquals("Радио Едно",found.get(0).name);assertEquals("България",found.get(0).genre);assertEquals("http://bg.example.org/one",found.get(0).streams.get(0));
        assertEquals("Radio One",found.get(1).name);assertEquals("France",found.get(1).genre);
    }
}
