package dev.cube.client;

import dev.cube.client.config.ConfigManager;
import dev.cube.client.core.*;
import dev.cube.client.core.Module;
import dev.cube.client.module.visual.EffectsModule;
import java.nio.file.*;

/** Needs Gson on the classpath. */
public class ConfigTests {
  static int fails = 0;
  static void check(String n, boolean ok){ System.out.println((ok?"PASS ":"FAIL ")+n); if(!ok) fails++; }
  public static void main(String[] a) throws Exception {
    Path dir = Files.createTempDirectory("cubecfg");
    ModuleManager mm = new ModuleManager(); ModuleRegistry.registerAll(mm);
    ConfigManager cm = new ConfigManager(dir, mm);
    EffectsModule fx = (EffectsModule) mm.get("effects").get();
    fx.setEnabled(true); fx.of(EffectsModule.Trigger.MACE).hue.set(222.0); fx.of(EffectsModule.Trigger.MACE).effect.set("Burst"); fx.keybind(75);
    mm.get("totem_pop_size").get().settings().forEach(s -> {});
    check("save profile", cm.save("Main") && cm.listProfiles().equals(java.util.List.of("Main")) && cm.activeProfile().equals("Main"));
    fx.of(EffectsModule.Trigger.MACE).hue.set(1.0); fx.of(EffectsModule.Trigger.MACE).effect.set("Ring"); fx.setEnabled(false); fx.keybind(-1);
    check("load restores settings, enabled flag and keybind", cm.load("Main") && fx.enabled() && fx.of(EffectsModule.Trigger.MACE).hue.get()==222.0 && fx.of(EffectsModule.Trigger.MACE).effect.get().equals("Burst") && fx.keybind()==75);
    check("invalid names rejected", !cm.save("../evil") && !cm.save("") && !cm.load("a/b") && !cm.delete("..") && !ConfigManager.isValidName("x".repeat(40)));
    check("rename", cm.rename("Main","Pvp") && cm.listProfiles().equals(java.util.List.of("Pvp")) && !cm.load("Main") && cm.activeProfile().equals("Pvp"));
    cm.save("Other"); check("rename onto existing refused", !cm.rename("Pvp","Other"));
    Path exp = dir.resolve("export.json"); check("export", cm.exportTo("Pvp", exp) && Files.exists(exp));
    check("import valid", cm.importFrom(exp,"Imported") && cm.listProfiles().contains("Imported"));
    Path junk = dir.resolve("junk.json"); Files.writeString(junk,"{not json"); check("import garbage refused", !cm.importFrom(junk,"Bad"));
    Path noMods = dir.resolve("nomods.json"); Files.writeString(noMods,"{\"x\":1}"); check("import without modules refused", !cm.importFrom(noMods,"Bad2"));
    // corrupt a stored profile: unknown module, wrong types, out-of-range value must not crash and must be clamped
    Files.writeString(dir.resolve("profiles").resolve("Corrupt.json"), "{\"modules\":{\"ghost\":{\"enabled\":true},\"effects\":{\"enabled\":true,\"settings\":{\"mace_size\":99999,\"mace_effect\":\"Nope\",\"mace_hue\":\"abc\",\"kill_player_enabled\":\"yes\"}}}}");
    check("corrupt profile loads safely", cm.load("Corrupt") && fx.of(EffectsModule.Trigger.MACE).size.get()==400.0 && !fx.of(EffectsModule.Trigger.MACE).effect.get().equals("Nope") && fx.of(EffectsModule.Trigger.MACE).hue.get()==222.0);
    check("delete", cm.delete("Imported") && !cm.listProfiles().contains("Imported") && !cm.delete("Imported"));
    check("all modules and settings survive a round trip", roundTrip(mm, cm));
    System.out.println(fails==0?"ALL PASSED":"FAILURES: "+fails);
  }
  static boolean roundTrip(ModuleManager mm, ConfigManager cm){
    // Change every numeric setting to its max, save, reset to defaults, load, compare.
    for (Module m : mm.all()) for (Setting<?> s : m.settings()) if (s instanceof Setting.Num n) n.set(n.max()); else if (s instanceof Setting.Bool b) b.set(!b.defaultValue());
    if(!cm.save("Full")) return false;
    for (Module m : mm.all()) for (Setting<?> s : m.settings()) s.reset();
    if(!cm.load("Full")) return false;
    for (Module m : mm.all()) for (Setting<?> s : m.settings()) {
      if (s instanceof Setting.Num n && n.get()!=n.max()) { System.out.println("  mismatch "+m.id()+"."+s.id()); return false; }
      if (s instanceof Setting.Bool b && b.get()==b.defaultValue()) { System.out.println("  mismatch "+m.id()+"."+s.id()); return false; }
    }
    return true;
  }
}
