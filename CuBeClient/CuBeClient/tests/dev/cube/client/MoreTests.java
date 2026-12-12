package dev.cube.client;

import dev.cube.client.gui.*;
import dev.cube.client.integration.*;
import dev.cube.client.util.*;

public class MoreTests {
  static int fails = 0;
  static void check(String n, boolean ok){ System.out.println((ok?"PASS ":"FAIL ")+n); if(!ok) fails++; }
  public static void main(String[] a){
    check("duration m:ss", Format.duration(59).equals("0:59") && Format.duration(3725).equals("1:02:05") && Format.duration(-4).equals("0:00"));
    check("day number", Format.dayNumber(0)==1 && Format.dayNumber(23999)==1 && Format.dayNumber(24000)==2 && Format.dayNumber(-5)==1);
    check("game clock", Format.gameClock(0).equals("06:00") && Format.gameClock(6000).equals("12:00") && Format.gameClock(18000).equals("00:00") && Format.gameClock(-6000).equals("00:00"));
    check("compass", Format.compass(0).equals("S") && Format.compass(90).equals("W") && Format.compass(180).equals("N") && Format.compass(-90).equals("E") && Format.compass(359).equals("S") && Format.compass(135).equals("NW"));
    check("durability colours", Format.durabilityColor(1)==0xFF3DDC84 && Format.durabilityColor(0)==0xFFE24B4A && Format.durabilityColor(7)==0xFF3DDC84);
    check("percent", Format.percent(0.256).equals("26%") && Format.percent(5).equals("100%") && Format.percent(-1).equals("0%"));

    Waypoint w = new Waypoint();
    check("add waypoint", w.add(new Waypoint.Point("Base","overworld",100,64,100,0xFF00FF00)));
    check("duplicate name same dimension rejected", !w.add(new Waypoint.Point("base","overworld",0,0,0,0)));
    check("same name other dimension ok", w.add(new Waypoint.Point("Base","nether",12,64,12,0)));
    check("bad names rejected", !w.add(new Waypoint.Point("","overworld",0,0,0,0)) && !w.add(new Waypoint.Point("<script>","overworld",0,0,0,0)) && !w.add(new Waypoint.Point("x".repeat(25),"overworld",0,0,0,0)));
    w.add(new Waypoint.Point("Farm","overworld",10,64,0,0));
    check("nearest first, per dimension", w.nearest("overworld",0,64,0).get(0).name().equals("Farm") && w.nearest("overworld",0,64,0).size()==2 && w.nearest("nether",0,0,0).size()==1);
    check("distance 3-4-5", Math.abs(Waypoint.distance(new Waypoint.Point("a","o",3,0,4,0),0,0,0)-5)<1e-9);
    Waypoint.Point north = new Waypoint.Point("n","o",0,0,-10,0), south = new Waypoint.Point("s","o",0,0,10,0), west = new Waypoint.Point("w","o",-10,0,0,0), east = new Waypoint.Point("e","o",10,0,0,0);
    check("yaw to cardinal points", Math.abs(Waypoint.yawTo(south,0,0))<1e-9 && Math.abs(Math.abs(Waypoint.yawTo(north,0,0))-180)<1e-9 && Math.abs(Waypoint.yawTo(west,0,0)-90)<1e-9 && Math.abs(Waypoint.yawTo(east,0,0)+90)<1e-9);
    check("angle delta shortest way", Math.abs(Waypoint.angleDelta(170,-170)-20)<1e-9 && Math.abs(Waypoint.angleDelta(-170,170)+20)<1e-9 && Math.abs(Waypoint.angleDelta(10,10))<1e-9);
    check("remove waypoint", w.remove("farm","overworld") && w.find("Farm","overworld").isEmpty());

    NotificationManager nm = new NotificationManager(2, 2);
    NotificationManager.Toast t1 = new NotificationManager.Toast("A","a",NotificationManager.Kind.INFO,1000), t2 = new NotificationManager.Toast("B","b",NotificationManager.Kind.INFO,1000), t3 = new NotificationManager.Toast("C","c",NotificationManager.Kind.WARNING,1000);
    check("push 2 visible", nm.push(t1,0) && nm.push(t2,0) && nm.visible().size()==2);
    check("duplicate dropped", !nm.push(t1,10));
    check("third queued", nm.push(t3,10) && nm.queued()==1 && nm.visible().size()==2);
    check("queue limit", nm.push(new NotificationManager.Toast("D","d",NotificationManager.Kind.INFO,1000),10) && !nm.push(new NotificationManager.Toast("E","e",NotificationManager.Kind.INFO,1000),10) );
    check("invalid duration rejected", !nm.push(new NotificationManager.Toast("x","x",NotificationManager.Kind.INFO,0),0));
    check("fade in/out", nm.visible().get(0).alpha(0)==0 && nm.visible().get(0).alpha(500)==1 && nm.visible().get(0).alpha(900)<1 && nm.visible().get(0).alpha(1000)==0);
    nm.tick(1100); check("expired replaced by queue", nm.visible().size()==2 && nm.visible().get(0).toast.title().equals("C") && nm.queued()==0);

    check("5 themes with unique ids", Theme.all().size()==5 && Theme.all().stream().map(Theme::id).distinct().count()==5 && Theme.byId("ember").isPresent() && Theme.byId("nope").isEmpty());
    boolean readable=true; for (Theme th: Theme.all()){ if(Theme.contrast(th.text(),th.panel())<7 || Theme.contrast(th.text(),th.card())<7 || Theme.contrast(th.textMuted(),th.panel())<3.0) readable=false; }
    check("themes readable (text >= 7:1, muted >= 3:1)", readable);
    check("contrast black/white = 21", Math.abs(Theme.contrast(0xFF000000,0xFFFFFFFF)-21)<0.01);

    SpotifyState sp = new SpotifyState();
    check("empty state", !sp.hasTrack() && sp.nameTagLine(true,30).isEmpty());
    sp.update("Lucid Dreams","Juice WRLD","https://i.scdn.co/x.jpg",239000,199000,true,1000);
    check("progress extrapolates", sp.progressMs(1000)==199000 && sp.progressMs(3000)==201000 && Math.abs(sp.fraction(1000)-199000.0/239000)<1e-9);
    check("progress capped at duration", sp.progressMs(1_000_000)==239000 && sp.trackEnded(1_000_000) && !sp.trackEnded(2000));
    sp.update("Lucid Dreams","Juice WRLD","https://i.scdn.co/x.jpg",239000,199000,false,1000); check("paused progress stays", sp.progressMs(50000)==199000 && !sp.trackEnded(50000));
    sp.update("Lucid Dreams","Juice WRLD","http://evil/x.jpg",239000,0,true,0); check("non-https artwork rejected", sp.albumArtUrl().isEmpty());
    check("name tag line", sp.nameTagLine(true,60).equals("♪ Lucid Dreams - Juice WRLD") && sp.nameTagLine(false,60).isEmpty() && sp.nameTagLine(true,10).length()==10 && sp.nameTagLine(true,10).endsWith("…"));
    sp.update("Song","",null,0,0,false,0); check("paused shows nothing above name", sp.nameTagLine(true,60).isEmpty() && sp.fraction(0)==0);
    check("marquee short = unchanged", SpotifyState.marquee("abc",10,0,5).equals("abc") && SpotifyState.marquee("abcdefghij",4,0,5).equals("abcd") && SpotifyState.marquee("abcdefghij",4,1000,5).equals("fghi") && SpotifyState.marquee("abcdefghij",4,2400,5).length()==4);

    DiscordPresence.Presence p = DiscordPresence.build("",true,true,"mc.example.net",true,false);
    check("presence with server", p.details().equals("Playing CuBe Client") && p.state().equals("Playing on mc.example.net") && p.showTimer());
    check("server hidden when not allowed", DiscordPresence.build("",true,true,"mc.example.net",false,false).state().equals("Multiplayer"));
    check("server hidden in streamer mode", DiscordPresence.build("",true,true,"mc.example.net",true,true).state().equals("Multiplayer"));
    check("menus / singleplayer", DiscordPresence.build("",false,false,null,true,false).state().equals("In the menus") && DiscordPresence.build("",true,false,null,true,false).state().equals("Singleplayer"));
    check("custom status + control chars cleaned", DiscordPresence.build("Hi\n\tthere",false,false,null,true,false).details().equals("Hi  there"));
    check("length limits", DiscordPresence.clean("x".repeat(300)).length()==128 && DiscordPresence.valid("a").length()>=2 && DiscordPresence.valid("").length()>=2 && DiscordPresence.valid(null).length()>=2);

    StreamerMode sm = new StreamerMode();
    check("off = no change", sm.sanitize("play.example.net").equals("play.example.net") && sm.coordinates("X: 12").equals("X: 12"));
    sm.enabled = true;
    check("hides ip and host", sm.sanitize("Server 192.168.1.5:25565 or mc.hypixel.net").equals("Server [hidden] or [hidden]") && sm.sanitize("hello world").equals("hello world") && sm.sanitize(null)==null);
    check("hides coordinates", sm.coordinates("X: 120 Y: 64.5 Z: -33").equals("X: ? Y: ? Z: ?"));
    check("keeps plain chat text", sm.sanitize("score 5 - 3 gg").equals("score 5 - 3 gg"));
    sm.hideSpotify = true; check("spotify/friends switches", !sm.showSpotify() && !sm.showFriends()); sm.hideFriendsOnline=false; check("friends switch off", sm.showFriends());
    sm.hideServerAddress=false; check("switch off address hiding", sm.sanitize("mc.hypixel.net").equals("mc.hypixel.net"));

    ReconnectPolicy rp = new ReconnectPolicy(4, 2000, 10000);
    check("backoff 2,4,8,10", rp.nextDelayMs()==2000 && rp.nextDelayMs()==4000 && rp.nextDelayMs()==8000 && rp.nextDelayMs()==10000);
    check("gives up after limit", !rp.canRetry() && rp.nextDelayMs()==-1 && rp.attempts()==4); rp.reset(); check("reset", rp.canRetry() && rp.nextDelayMs()==2000);
    System.out.println(fails==0?"ALL PASSED":"FAILURES: "+fails);
  }
}
