import dev.cube.client.util.*;
import dev.cube.client.optimizer.*;
import dev.cube.client.gui.ColorMath;
import dev.cube.client.nametag.NameTagAnimation;
import dev.cube.client.cosmetics.*;
import dev.cube.client.emotes.EmoteWheel;
import dev.cube.client.creator.CreatorRegistry;
import dev.cube.client.integration.*;
import java.security.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

public class LogicTests {
  static int fails = 0;
  static void check(String name, boolean ok){ System.out.println((ok?"PASS ":"FAIL ")+name); if(!ok) fails++; }
  public static void main(String[] a) throws Exception {
    CpsCounter c = new CpsCounter(); for(int i=0;i<5;i++) c.click(1000+i*100);
    check("cps 5 in window", c.cps(1500)==5); check("cps drops after 1s", c.cps(2300)==1 || c.cps(2300)==2);
    ComboTracker ct = new ComboTracker(2000); ct.hit(0); ct.hit(500); ct.hit(900);
    check("combo 3", ct.combo(1000)==3); check("combo expires", ct.combo(5000)==0); ct.gotHit(); check("combo reset on hit", ct.combo(1000)==0);
    check("speed", Math.abs(Speedometer.blocksPerSecond(3,4,1)-5)<1e-9 && Speedometer.blocksPerSecond(1,1,0)==0);

    FrameMonitor fm = new FrameMonitor(4); for (int ms : new int[]{10,10,20,10}) fm.recordNanos(ms*1_000_000L);
    check("avg fps", Math.abs(fm.averageFps()-1000/12.5)<1e-6); check("min fps", Math.abs(fm.minFps()-50)<1e-6); check("current fps", Math.abs(fm.currentFps()-100)<1e-6);
    fm.recordNanos(40_000_000L); check("ring overwrites oldest", Math.abs(fm.minFps()-25)<1e-6);
    DynamicRenderDistance d = new DynamicRenderDistance(6, 16, 5000);
    check("lowers when slow", d.suggest(40,90,12,0)==11);
    check("cooldown holds", d.suggest(40,90,11,1000)==11);
    check("raises when fast", d.suggest(200,90,11,10000)==12);
    check("never above user max", new DynamicRenderDistance(6,12,0).suggest(999,60,12,0)==12);
    check("never below min", new DynamicRenderDistance(6,12,0).suggest(1,60,6,0)==6);
    check("profiles ordered", OptimizerProfile.QUALITY.maxRenderDistance>OptimizerProfile.EXTREME.maxRenderDistance && OptimizerProfile.values().length==4);

    check("hex parse", ColorMath.parseHex("#00ff00")==0xFF00FF00 && ColorMath.parseHex("zz")==null && ColorMath.parseHex("#80112233")==0x80112233);
    check("hsv red", ColorMath.hsv(0,1,1)==0xFFFF0000 && ColorMath.hsv(1.0/3,1,1)==0xFF00FF00);
    double[] hsv = ColorMath.toHsv(0xFF3366CC); check("hsv roundtrip", Math.abs(ColorMath.red(ColorMath.hsv(hsv[0],hsv[1],hsv[2]))-0x33)<=1);
    ColorMath.Gradient g = ColorMath.Gradient.of(0xFF000000,0xFF00FF00);
    check("black-to-green gradient", g.sample(0)==0xFF000000 && g.sample(1)==0xFF00FF00 && ColorMath.green(g.sample(0.5))==128);
    check("lerp clamps", ColorMath.lerp(0xFF000000,0xFFFFFFFF,5)==0xFFFFFFFF);

    int r0 = NameTagAnimation.color(NameTagAnimation.Style.RAINBOW,0xFFFFFFFF,0,0,1), r1 = NameTagAnimation.color(NameTagAnimation.Style.RAINBOW,0xFFFFFFFF,0,5,1);
    check("rainbow period 5s", r0==r1);
    check("rainbow differs per char", NameTagAnimation.color(NameTagAnimation.Style.RAINBOW,0xFFFFFFFF,0,0,1)!=NameTagAnimation.color(NameTagAnimation.Style.RAINBOW,0xFFFFFFFF,4,0,1));
    check("blink toggles alpha", ColorMath.alpha(NameTagAnimation.color(NameTagAnimation.Style.BLINKING,0xFFFFFFFF,0,0.6,1))==0x40 && ColorMath.alpha(NameTagAnimation.color(NameTagAnimation.Style.BLINKING,0xFFFFFFFF,0,0.1,1))==255);
    boolean allOpaque=true; for (NameTagAnimation.Style s: NameTagAnimation.Style.values()) for(int i=0;i<10;i++) for(double t=0;t<5;t+=0.37){ int col=NameTagAnimation.color(s,0xFF4488FF,i,t,1.5); if(s!=NameTagAnimation.Style.BLINKING && ColorMath.alpha(col)!=255) allOpaque=false; }
    check("styles keep alpha 255 (except blink)", allOpaque);
    check("shake deterministic+small", NameTagAnimation.offset(NameTagAnimation.Style.SHAKING,2,1.0,1).equals(NameTagAnimation.offset(NameTagAnimation.Style.SHAKING,2,1.0,1)) && Math.abs(NameTagAnimation.offset(NameTagAnimation.Style.SHAKING,2,1.0,1).dx())<=1.21);
    check("flip scale within [-1,1]", Math.abs(NameTagAnimation.offset(NameTagAnimation.Style.FLIPPING,1,0.7,1).scaleX())<=1);
    check("scroll offset wraps", NameTagAnimation.scrollOffset(100,1,7)>=0 && NameTagAnimation.scrollOffset(100,1,7)<7 && NameTagAnimation.scrollOffset(1,1,0)==0);

    CosmeticStore st = new CosmeticStore();
    st.addToCatalog(new CosmeticStore.Item("hat_santa","Santa Hat",CosmeticCategory.HATS,Rarity.EPIC));
    st.addToCatalog(new CosmeticStore.Item("hat_top","Top Hat",CosmeticCategory.HATS,Rarity.RARE));
    st.addToCatalog(new CosmeticStore.Item("wing_gold","Gold Wings",CosmeticCategory.WINGS,Rarity.LEGENDARY));
    boolean dup=false; try{ st.addToCatalog(new CosmeticStore.Item("hat_top","x",CosmeticCategory.HATS,Rarity.COMMON)); }catch(IllegalStateException e){dup=true;}
    check("duplicate cosmetic rejected", dup);
    st.equip("hat_santa"); st.equip("hat_top"); st.equip("wing_gold");
    check("one hat per slot", st.equippedIn(CosmeticCategory.HATS).get().equals("hat_top") && st.equippedAll().size()==2);
    check("unknown id rejected", !st.equip("nope") && !st.toggleFavorite("nope"));
    st.unequip(CosmeticCategory.HATS); check("unequip", st.equippedIn(CosmeticCategory.HATS).isEmpty());
    check("favorite toggle", st.toggleFavorite("hat_top") && st.isFavorite("hat_top") && !st.toggleFavorite("hat_top"));
    check("recent order", st.recentlyUsed().get(0).equals("wing_gold") && st.recentlyUsed().size()==3);
    CosmeticDesign des = new CosmeticDesign().addLayer(new CosmeticDesign.Layer(ColorMath.Gradient.of(0xFF000000,0xFF00FF00)));
    check("preset save/load copy", st.savePreset("My Design",des) && st.preset("My Design").isPresent() && st.preset("My Design").get()!=des && !st.savePreset("bad/name",des));
    check("gradient top->bottom", des.colorAt(0.5,0,0)==0xFF000000 && des.colorAt(0.5,1,0)==0xFF00FF00);
    des.layers.get(0).direction=CosmeticDesign.Direction.BOTTOM_TO_TOP; check("gradient bottom->top", des.colorAt(0.5,0,0)==0xFF00FF00);
    des.layers.get(0).direction=CosmeticDesign.Direction.LEFT_TO_RIGHT; check("gradient left->right", des.colorAt(1,0.5,0)==0xFF00FF00);
    des.layers.get(0).alpha=0.5; check("transparency 50%", Math.abs(ColorMath.alpha(des.colorAt(1,0.5,0))-128)<=1);
    CosmeticDesign anim = new CosmeticDesign().addLayer(new CosmeticDesign.Layer(ColorMath.Gradient.of(0xFFFF0000,0xFF0000FF)));
    anim.layers.get(0).animation=CosmeticDesign.Animation.RAINBOW; check("animated differs over time", anim.colorAt(0,0.3,0)!=anim.colorAt(0,0.3,2));
    for (CosmeticDesign.Animation an: CosmeticDesign.Animation.values()){ anim.layers.get(0).animation=an; int col=anim.colorAt(0.3,0.7,1.23); if(ColorMath.alpha(col)!=255){ check("anim "+an+" alpha",false);} }
    check("categories complete", CosmeticCategory.values().length==19 && Rarity.values().length==5);

    EmoteWheel w = new EmoteWheel(8);
    check("wheel up=0", w.slotAt(0,-50,10)==0); check("wheel right=2", w.slotAt(50,0,10)==2); check("wheel down=4", w.slotAt(0,50,10)==4); check("wheel left=6", w.slotAt(-50,0,10)==6);
    check("wheel deadzone", w.slotAt(2,2,10)==-1); check("wheel assign bounds", w.assign(3,"wave") && !w.assign(8,"x") && w.emoteAt(3).equals("wave"));

    KeyPairGenerator kpg = KeyPairGenerator.getInstance("Ed25519"); KeyPair owner = kpg.generateKeyPair(), attacker = kpg.generateKeyPair();
    UUID u = UUID.randomUUID();
    byte[] payload = ("cube-creators-v1;seq=3\n"+u+"|StreamerX|STAR|#FF8800\n").getBytes(StandardCharsets.UTF_8);
    java.util.function.BiFunction<KeyPair,byte[],String> sign = (kp,p)->{ try{ Signature s=Signature.getInstance("Ed25519"); s.initSign(kp.getPrivate()); s.update(p); return Base64.getEncoder().encodeToString(s.sign()); }catch(Exception e){throw new RuntimeException(e);} };
    CreatorRegistry reg = new CreatorRegistry(owner.getPublic());
    check("owner-signed list accepted", reg.load(payload, sign.apply(owner,payload)) && reg.isCreator(u) && reg.lookup(u).get().name().equals("StreamerX"));
    byte[] tampered = ("cube-creators-v1;seq=4\n"+u+"|StreamerX|STAR|#FF8800\n"+UUID.randomUUID()+"|Cheater|STAR|#FF0000\n").getBytes(StandardCharsets.UTF_8);
    check("tampered list rejected", !reg.load(tampered, sign.apply(owner,payload)));
    check("attacker-signed list rejected", !reg.load(tampered, sign.apply(attacker,tampered)));
    byte[] old = ("cube-creators-v1;seq=2\n").getBytes(StandardCharsets.UTF_8);
    check("replayed older list rejected", !reg.load(old, sign.apply(owner,old)) && reg.isCreator(u));
    check("garbage signature rejected", !reg.load(payload, "!!!notbase64") );
    byte[] newer = ("cube-creators-v1;seq=5\n").getBytes(StandardCharsets.UTF_8);
    check("newer list replaces", reg.load(newer, sign.apply(owner,newer)) && !reg.isCreator(u));

    check("pkce rfc7636 vector", Pkce.challenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk").equals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM"));
    String v = Pkce.newVerifier(); check("verifier length ok & unique", v.length()>=43 && v.length()<=128 && !v.equals(Pkce.newVerifier()) && v.matches("[A-Za-z0-9_-]+"));
    check("skin name validation", SkinLookup.isValidName("Notch") && !SkinLookup.isValidName("a") && !SkinLookup.isValidName("bad name/../x") && !SkinLookup.isValidName(null));
    boolean threw=false; try{ SkinLookup.profileUrl("../etc"); }catch(IllegalArgumentException e){threw=true;} check("invalid name never becomes url", threw && SkinLookup.profileUrl("Notch").endsWith("/Notch"));
    System.out.println(fails==0?"ALL PASSED":"FAILURES: "+fails);
  }
}
