package dev.cube.client;

import dev.cube.client.core.ModuleManager;
import dev.cube.client.core.Module;
import dev.cube.client.module.player.DropProtectionModule;
import dev.cube.client.module.visual.*;
import dev.cube.client.gui.ColorMath;

public class ModuleTests {
  static int fails = 0;
  static void check(String n, boolean ok){ System.out.println((ok?"PASS ":"FAIL ")+n); if(!ok) fails++; }
  public static void main(String[] a){
    ModuleManager mm = new ModuleManager(); ModuleRegistry.registerAll(mm);
    check("registry has 12 unique modules", mm.all().size()==12);
    check("six essentials are PARTIAL", mm.all().stream().filter(m->m.status()==Module.Status.PARTIAL).count()==6);

    DropProtectionModule dp = (DropProtectionModule) mm.get("drop_protection").get();
    check("disabled allows drops", dp.allowDrop(0, 0));
    dp.setEnabled(true);
    check("unprotected slot allowed", dp.allowDrop(5, 0));
    check("protected slot: first press blocked", !dp.allowDrop(0, 1000));
    check("protected slot: second press in window allowed", dp.allowDrop(0, 1400));
    check("after allow, next press blocked again", !dp.allowDrop(0, 1500));
    check("second press too late blocked", !dp.allowDrop(0, 1500+5000));
    check("different slot resets", !dp.allowDrop(0, 9000) && dp.allowDrop(5,9100));
    dp.mode.set(DropProtectionModule.BLOCK); check("block mode never allows", !dp.allowDrop(0,0) && !dp.allowDrop(0,10));
    dp.slots.set("2, 3,x,-4,500"); check("slots parsed, junk ignored", DropProtectionModule.parseSlots("2, 3,x,-4,500").equals(java.util.Set.of(2,3)) && !dp.allowDrop(2,0) && dp.allowDrop(0,0));
    dp.allSlots.set(true); check("protect all", !dp.allowDrop(40,0));

    EffectsModule fx = (EffectsModule) mm.get("effects").get();
    EffectsModule.Trigger KP=EffectsModule.Trigger.KILL_PLAYER, KM=EffectsModule.Trigger.KILL_MOB, MA=EffectsModule.Trigger.MACE, TP=EffectsModule.Trigger.TOTEM_POP;
    check("disabled plays nothing", !fx.shouldPlay(MA));
    fx.setEnabled(true);
    check("triggers follow own switches", fx.shouldPlay(KP) && !fx.shouldPlay(KM) && fx.shouldPlay(TP));
    fx.of(KM).enabled.set(true); check("mob kills toggle on", fx.shouldPlay(KM));
    check("default colour used when custom off", (fx.effectColor(KP,0xFF123456)&0xFFFFFF)==0x123456 && (fx.effectColor(KP,0xFF123456)>>>24)==255);
    fx.of(KP).customColor.set(true); fx.of(KP).hue.set(120.0); fx.of(KP).saturation.set(100.0); fx.of(KP).brightness.set(100.0);
    check("custom colour from HSB", fx.effectColor(KP,0)==0xFF00FF00);
    check("other trigger colour unaffected", !fx.of(MA).customColor.get());
    fx.of(KP).opacity.set(50.0); check("opacity sets alpha", Math.abs((fx.effectColor(KP,0)>>>24)-128)<=1);
    fx.of(KP).size.set(9999.0); check("size clamps to 400", fx.of(KP).size.get()==400.0);
    fx.of(KP).hue.set(-5.0); check("hue clamps to 0", fx.of(KP).hue.get()==0.0);
    fx.of(KP).effect.set("Nonsense"); check("bad choice rejected", fx.of(KP).effect.get().equals("Shockwave"));
    fx.of(KP).effect.set("Burst"); fx.of(KP).speed.set(250.0); fx.copyToAll(KP);
    check("copy to all copies look", fx.of(MA).effect.get().equals("Burst") && fx.of(TP).speed.get()==250.0 && fx.of(MA).customColor.get());
    fx.of(MA).enabled.set(false); fx.copyToAll(KP); check("copy keeps on/off switch", !fx.of(MA).enabled.get());
    fx.resetTrigger(KP); check("reset trigger to defaults", fx.of(KP).size.get()==100.0 && fx.of(KP).effect.get().equals("Shockwave") && !fx.of(KP).customColor.get() && fx.of(KP).enabled.get());
    check("each trigger has own setting ids", fx.settings().size()==40 && fx.settings().stream().map(x->x.id()).distinct().count()==40);

    EffectMath.RingState s0 = EffectMath.shockwave(0,100,100), sMid = EffectMath.shockwave(0.4,100,100), sEnd = EffectMath.shockwave(0.8,100,100);
    check("ring starts small and opaque", s0.radius()==0 && s0.alpha()==1);
    check("ring grows and fades", sMid.radius()>s0.radius() && sMid.alpha()<1 && sMid.alpha()>0);
    check("ring finished -> invisible", sEnd.alpha()==0 && EffectMath.isFinished(0.8,100));
    check("faster speed ends sooner", EffectMath.lifetimeSec(200) < EffectMath.lifetimeSec(100));
    check("bigger size bigger ring", EffectMath.shockwave(0.4,200,100).radius() > sMid.radius());
    check("particle count scales", EffectMath.particleCount(100)==24 && EffectMath.particleCount(200)==48 && EffectMath.particleCount(0)==0 && EffectMath.particleCount(-50)==0);
    check("screenshot colour (261,45,100) is violet-ish", ColorMath.blue(EffectMath.color(261,45,100))>ColorMath.green(EffectMath.color(261,45,100)));

    ScaleModules.HandheldItems h = (ScaleModules.HandheldItems) mm.get("handheld_items").get();
    check("disabled = factor 1", h.factor()==1.0); h.setEnabled(true); h.scale.set(150.0); check("scale 150%", h.factor()==1.5); h.scale.set(1.0); check("scale clamps at 10%", h.factor()==0.1);
    ScaleModules.DroppedItemScale d = (ScaleModules.DroppedItemScale) mm.get("dropped_item_scale").get(); d.setEnabled(true); d.scale.set(999.0); check("dropped scale clamps 300%", d.factor()==3.0);
    ScaleModules.TotemPopSize t = (ScaleModules.TotemPopSize) mm.get("totem_pop_size").get();
    check("disabled totem scale 1", t.scaleAt(0.5)==1.0); t.setEnabled(true); t.size.set(284.0);
    check("totem starts at 40% of size", Math.abs(t.scaleAt(0)-2.84*0.4)<1e-9); check("totem reaches full size", Math.abs(t.scaleAt(0.3)-2.84)<1e-9 && Math.abs(t.scaleAt(1)-2.84)<1e-9);
    ScaleModules.DroppedLoot l = (ScaleModules.DroppedLoot) mm.get("dropped_loot").get();
    check("loot default spin", l.spinDegreesPerSecond()==45); l.setEnabled(true); l.style.set("Flat"); check("flat no spin", l.spinDegreesPerSecond()==0); l.style.set("Spin"); l.spinSpeed.set(200.0); check("spin 2x", l.spinDegreesPerSecond()==180);
    h.scale.set(200.0); h.offhandScale.set(50.0); h.offsetX.set(10.0); h.mirrorOffhand.set(true);
    check("main and off hand scale separate", h.factor(false)==2.0 && h.factor(true)==0.5);
    check("offset mirrored for off hand", h.offsetXFor(false)==10 && h.offsetXFor(true)==-10);
    h.mirrorOffhand.set(false); check("mirror can be off", h.offsetXFor(true)==10);
    h.rotY.set(999.0); check("rotation clamps", h.rotY.get()==180.0);
    d.scale.set(100.0); check("stack scaling off by default", d.factorFor(64)==1.0); d.stackScaling.set(true);
    check("bigger stacks grow, capped", d.factorFor(64)>d.factorFor(2) && d.factorFor(1)==1.0 && d.factorFor(1000000)<=3.0);
    t.size.set(100.0); t.style.set("Bounce"); check("bounce stays near size", Math.abs(t.scaleAt(0.5)-1.0)<0.15);
    t.style.set("Spin"); check("spin reaches 360", Math.abs(t.spinDegrees(0.5)-360)<1e-9 && t.spinDegrees(0)==0); t.style.set("Pop"); check("pop no spin", t.spinDegrees(0.5)==0);
    t.opacity.set(50.0); check("totem opacity + fade", t.alphaAt(0.5)==0.5 && t.alphaAt(1.0)==0 && t.alphaAt(0.9)<0.5);
    t.hideAnimation.set(true); check("totem hide -> alpha 0", t.alphaAt(0.3)==0); t.hideAnimation.set(false);
    t.duration.set(200.0); check("totem duration 200%", t.durationSeconds(1.0)==2.0);
    check("totem tint off = white", t.tintColor()==0xFFFFFFFF); t.tint.set(true); t.hue.set(0.0); check("totem tint on = coloured", t.tintColor()!=0xFFFFFFFF && ColorMath.red(t.tintColor())>ColorMath.blue(t.tintColor()));
    l.bobAmplitude.set(200.0); l.bobbing.set(true); check("bob: zero at 0s and 1s, peak 0.1 at 0.5s with 200%", Math.abs(l.bobOffset(0))<1e-9 && Math.abs(l.bobOffset(1.0))<1e-9 && Math.abs(l.bobOffset(0.5)-0.1)<1e-9); l.bobbing.set(false); check("bobbing off -> 0", l.bobOffset(0.25)==0);
    dp.allSlots.set(true); dp.hotbarOnly.set(true); dp.slots.set("30"); dp.mode.set(DropProtectionModule.BLOCK);
    check("hotbar only: slot 20 allowed, slot 3 blocked, listed 30 blocked", dp.allowDrop(20,0) && !dp.allowDrop(3,0) && !dp.allowDrop(30,0));
    check("blocked message by mode", dp.blockedMessage().equals("Drop blocked")); dp.mode.set(DropProtectionModule.DOUBLE_TAP); check("double tap message", dp.blockedMessage().equals("Press again to drop")); dp.notifyOnBlock.set(false); check("notice can be off", dp.blockedMessage().isEmpty());
    System.out.println(fails==0?"ALL PASSED":"FAILURES: "+fails);
  }
}
