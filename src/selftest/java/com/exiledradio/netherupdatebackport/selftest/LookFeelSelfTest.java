package com.exiledradio.netherupdatebackport.selftest;

import com.exiledradio.backportcore.asm.DistortionTransformer;
import com.exiledradio.backportcore.presentation.Contribution;
import com.exiledradio.backportcore.presentation.GameVersion;
import com.exiledradio.backportcore.presentation.LoadingRevision;
import com.exiledradio.backportcore.presentation.Presentation;
import com.exiledradio.backportcore.presentation.Splashes;
import com.exiledradio.backportcore.presentation.option.OptionScreen;
import com.exiledradio.backportcore.presentation.option.PresentationOption;
import com.exiledradio.backportcore.presentation.versions.Look116;
import com.exiledradio.netherupdatebackport.NetherUpdateBackport;
import net.minecraft.util.ResourceLocation;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Stream Lf: 1.16's look and feel. Since 1.1.2 Backport Core owns every piece but the panorama, its overlay and the
 * music (Core's {@code presentation.versions.Look116}, patches P70 and P71): this checks that this mod still declares
 * 1.16 and that Core's pieces are there and right with it installed.
 */
public final class LookFeelSelfTest implements SelfTest {

    private static final String ID = NetherUpdateBackport.MOD_ID;
    private static final String CORE = "backportcore";

    @Override
    public String name() {
        return "lookfeel";
    }

    @Override
    public void run(Check c) throws Exception {
        registration(c);
        panorama(c);
        splashes(c);
        options(c);
        hooks(c);
        patches(c);
        lang(c);
    }

    // ------------------------------------------------------------------------------------------

    private static void registration(Check c) {
        Contribution v116 = Presentation.contribution("1.16");
        Contribution v1162 = Presentation.contribution("1.16.2");
        c.ok(v116 != null && v116.owners().contains(ID), "1.16 is registered by " + ID + ": " + v116);
        c.ok(v1162 != null && v1162.owners().contains(ID), "1.16.2 is registered by " + ID + ": " + v1162);
        Contribution v1164 = Presentation.contribution("1.16.4");
        c.ok(v1164 != null && v1164.owners().contains(ID), "1.16.4 is registered by " + ID + " (the Accessibility Guide)");
        // On its own (this dev server) 1.16.4 is the newest version: 1.16 wins every single-slot piece.
        c.eq(GameVersion.parse("1.16.4"), Presentation.newest(), "the newest installed version");
        c.ok(Presentation.isAtLeast("1.16"), "isAtLeast(1.16)");
        c.eq(LoadingRevision.DATA_1_16, Presentation.loadingRevision(), "the world-loading screen revision");
        // The single slots Core finished (Core 1.1.0): 1.16.5's assets, text and warning.
        String[][] assets = {
                {"textures/gui/title/minecraft.png", "textures/gui/title/minecraft.png", "256x256"},
                {"textures/gui/title/mojangstudios.png", "textures/gui/title/mojangstudios.png", null},
                {"textures/gui/widgets.png", "textures/gui/widgets.png", "256x256"},
                {"textures/gui/checkbox.png", "textures/gui/checkbox.png", "64x64"},
        };
        for (String[] a : assets) {
            ResourceLocation src = Presentation.asset(a[0]);
            c.eq(new ResourceLocation(CORE, "look/1.16/" + a[1]), src, "Core serves vanilla's " + a[0] + " from its own 1.16 copy");
            int[] size;
            try {
                size = src == null ? null : pngSize(src);
            } catch (IOException e) {
                size = null;
            }
            c.ok(size != null && (a[2] == null || a[2].equals(size[0] + "x" + size[1])), a[1] + " is in the jar: " + Arrays.toString(size));
        }
        c.eq(new ResourceLocation(CORE, "look/1.16/textures/gui/accessibility.png"), Presentation.titleAccessibilityIcon(), "the title screen's Accessibility icon");
        String[] warn = Presentation.multiplayerWarning();
        c.ok(warn != null && "multiplayerWarning.header".equals(warn[0]) && "multiplayerWarning.check".equals(warn[2]),
                "the multiplayer warning uses vanilla's keys: " + Arrays.toString(warn));
        c.ok(Presentation.vanillaTexts().contains(new ResourceLocation(CORE, "look/1.16/vanilla_text")), "1.16's vanilla text is registered");
        c.eq(com.exiledradio.backportcore.presentation.VanillaRevisions.Startup.STUDIOS_1_16,
                com.exiledradio.backportcore.presentation.VanillaRevisions.startup(), "the startup screen is 1.16's");
    }

    private static void panorama(Check c) throws IOException {
        List<Presentation.Panorama> all = Presentation.panoramas();
        Presentation.Panorama last = all.isEmpty() ? null : all.get(all.size() - 1);
        if (!c.ok(last != null && last.version.equals(GameVersion.parse("1.16")), "the newest panorama is 1.16's: " + all.size() + " panoramas")) {
            return;
        }
        for (int i = 0; i < 6; i++) {
            ResourceLocation face = last.faces[i];
            // Core's 1.16 look ships the faces.
            c.eq(new ResourceLocation("backportcore", "look/1.16/textures/gui/title/background/panorama_" + i + ".png"), face, "panorama face " + i);
            int[] size = pngSize(face);
            c.ok(size != null && size[0] == 1024 && size[1] == 1024, "face " + i + " is 1.16.5's 1024x1024 image: " + Arrays.toString(size));
        }
        ResourceLocation overlay = Presentation.panoramaOverlay();
        c.eq(new ResourceLocation(ID, "textures/gui/title/background/panorama_overlay.png"), overlay, "the panorama overlay");
        int[] size = overlay == null ? null : pngSize(overlay);
        c.ok(size != null && size[0] == 1 && size[1] == 1, "1.16.5's overlay is one clear pixel: " + Arrays.toString(size));
        for (String tex : new String[] {"textures/gui/container/gamemode_switcher.png", "textures/misc/nausea.png"}) {
            c.ok(pngSize(new ResourceLocation(CORE, "look/1.16/" + tex)) != null, tex + " is in Core's jar");
            c.ok(pngSize(new ResourceLocation(ID, tex)) == null, tex + " is no longer in this mod's jar");
        }
    }

    private static final String[] ADDED = {"Moderately attractive!", "Wash your hands!", "Music by Lena Raine!", "Zoglin!?",
            "Black lives matter!", "Don’t touch your face!", "Stand up for equality in your community!"};
    private static final String[] REMOVED = {"Sexy!", "Undocumented!", "Popping tags!", "Huge tracts of land!",
            "Getting ready to show!", "Getting ready to speak!"};

    private static void splashes(Check c) throws IOException {
        List<String> added = lines(new ResourceLocation(CORE, "look/1.16/texts/splashes_added.txt"));
        List<String> removed = lines(new ResourceLocation(CORE, "look/1.16/texts/splashes_removed.txt"));
        c.eq(41, added.size(), "1.16.5 adds this many splashes to 1.15.2's");
        c.eq(14, removed.size(), "1.16.5 removes this many");
        List<String> base = lines("/assets/minecraft/texts/splashes.txt");
        c.ok(base.size() > 300, "1.12.2's splashes.txt is readable: " + base.size());
        List<String> pool = Splashes.pool(base, Presentation.installed(), f -> lines(f));
        for (String s : ADDED) {
            c.ok(pool.contains(s), "the splash pool has 1.16's \"" + s + "\"");
        }
        for (String s : REMOVED) {
            c.ok(base.contains(s) && !pool.contains(s), "the splash pool lost \"" + s + "\"");
        }
        Set<String> expected = new LinkedHashSet<String>(base);
        expected.removeAll(removed);
        expected.addAll(added);
        // Core's own 1.13 to 1.15 splash changes (Core 1.4.7) apply below 1.16 too, so the pool is no longer exactly
        // 1.12.2's set with 1.16's changes: the checks above cover 1.16's own; here, no splash is listed twice.
        Set<String> extra = new LinkedHashSet<String>(pool);
        extra.removeAll(expected);
        c.ok(new LinkedHashSet<String>(pool).size() == pool.size(), "pool: no splash twice (" + extra.size() + " from 1.13 to 1.15)");
    }

    private static void options(Check c) {
        Map<String, PresentationOption> byId = new HashMap<String, PresentationOption>();
        for (PresentationOption o : Presentation.options()) {
            byId.put(o.id(), o);
        }
        Object[][] want = {
                {Look116.ENTITY_DISTANCE, OptionScreen.VIDEO, "1.16", "options.entityDistanceScaling"},
                {Look116.DISTORTION, OptionScreen.ACCESSIBILITY, "1.16.2", "options.screenEffectScale"},
                {Look116.FOV_EFFECTS, OptionScreen.ACCESSIBILITY, "1.16.2", "options.fovEffectScale"},
        };
        for (Object[] w : want) {
            PresentationOption o = (PresentationOption) w[0];
            c.ok(byId.get(o.id()) == o && o.isCoreOwned(), o.id() + " is registered, Core's");
            c.ok(o.id().startsWith(ID + ":"), o.id() + " keeps this mod's id (saved values carry over)");
            c.eq(w[1], o.screen(), o.id() + "'s screen");
            c.eq(GameVersion.parse((String) w[2]), o.since(), o.id() + "'s since");
            c.eq(w[3], o.labelKey(), o.id() + "'s label");
            c.ok(o.isShown(), o.id() + " shows at the newest version");
        }
        c.eq(0.5, Look116.ENTITY_DISTANCE.min(), "Entity Distance min");
        c.eq(5.0, Look116.ENTITY_DISTANCE.max(), "Entity Distance max");
        c.eq(1.0, Look116.ENTITY_DISTANCE.defaultValue(), "Entity Distance default");
        c.eq(1.25, Look116.ENTITY_DISTANCE.snap(1.3), "Entity Distance moves in steps of 25%");
        c.eq(1.0, Look116.DISTORTION.defaultValue(), "Distortion Effects default");
        c.eq(1.0, Look116.FOV_EFFECTS.defaultValue(), "FOV Effects default");

        List<String> video = ids(Presentation.optionsOn(OptionScreen.VIDEO));
        int d = video.indexOf(Look116.DISTORTION.id());
        int e = video.indexOf(Look116.ENTITY_DISTANCE.id());
        int f = video.indexOf(Look116.FOV_EFFECTS.id());
        c.ok(d >= 0 && e >= 0 && f >= 0, "Video Settings shows all three (one option on two screens): " + video);
        c.eq("ENTITY_SHADOWS", Look116.DISTORTION.after(), "Distortion Effects follows Entity Shadows");
        c.eq(Look116.DISTORTION.id(), Look116.ENTITY_DISTANCE.after(), "Entity Distance follows Distortion Effects");
        c.eq(Look116.ENTITY_DISTANCE.id(), Look116.FOV_EFFECTS.after(), "FOV Effects follows Entity Distance");
        List<String> access = ids(Presentation.optionsOn(OptionScreen.ACCESSIBILITY));
        int ad = access.indexOf(Look116.DISTORTION.id());
        int af = access.indexOf(Look116.FOV_EFFECTS.id());
        c.ok(ad >= 0 && af == ad + 1, "Accessibility Settings shows Distortion Effects then FOV Effects: " + access);
        c.ok(Look116.DISTORTION.alsoOn().contains(OptionScreen.VIDEO) && Look116.FOV_EFFECTS.alsoOn().contains(OptionScreen.VIDEO),
                "both are also on Video Settings (no mirrored copies)");
        c.eq("options.off", Look116.DISTORTION.zeroKey(), "Distortion Effects reads OFF at zero");
        c.eq("options.off", Look116.FOV_EFFECTS.zeroKey(), "FOV Effects reads OFF at zero");
        c.eq("options.screenEffectScale.tooltip", Look116.DISTORTION.tooltipKey(), "Distortion Effects' tooltip");
        c.eq("options.fovEffectScale.tooltip", Look116.FOV_EFFECTS.tooltipKey(), "FOV Effects' tooltip");
        Look116.FOV_EFFECTS.set(0.25);
        c.eq(0.5F, Look116.fovEffectScale(), "FOV Effects at 25% scales by its root, 0.5 (1.16.2's sqrt)");
        Look116.FOV_EFFECTS.reset();
    }

    private static List<String> ids(List<PresentationOption> options) {
        List<String> out = new ArrayList<String>();
        for (PresentationOption o : options) {
            out.add(o.id());
        }
        return out;
    }

    private static void hooks(Check c) {
        c.eq(2.0F, Look116.portalWobble(2.0F), "full Distortion Effects keeps the wobble");
        Look116.DISTORTION.set(0.5);
        c.eq(0.5F, Look116.portalWobble(2.0F), "Distortion Effects at 50% scales the wobble by its square");
        Look116.DISTORTION.set(0.0);
        c.eq(0.0F, Look116.portalWobble(2.0F), "Distortion Effects off removes it");
        Look116.DISTORTION.reset();
        c.eq(1.5, Look116.entityDistance(1.5), "Entity Distance at 100% keeps vanilla's weight");
        Look116.ENTITY_DISTANCE.set(2.0);
        c.eq(3.0, Look116.entityDistance(1.5), "Entity Distance at 200% doubles it");
        Look116.ENTITY_DISTANCE.reset();
    }

    /** Core's P70 and P71 against the dev jar's MCP-named classes and Forge's SRG-named jar, then a stack check. */
    private static void patches(Check c) throws IOException {
        String[][] targets = {
                {"net.minecraft.client.renderer.EntityRenderer", "portalWobble", "setupCameraTransform", "func_78479_a"},
                {"net.minecraft.client.renderer.RenderGlobal", "entityDistance", "setupTerrain", "func_174970_a"},
        };
        for (String[] t : targets) {
            byte[] dev = classBytes(t[0]);
            check(c, "dev " + t[0], dev == null ? null : DistortionTransformer.patchForTest(t[0], dev), t);
        }
        File srg = new File(System.getProperty("user.home"),
                ".gradle/caches/minecraft/net/minecraftforge/forge/1.12.2-14.23.5.2847/stable/39/forge-1.12.2-14.23.5.2847-srgBin.jar");
        if (!c.ok(srg.isFile(), "Forge's SRG jar is in the Gradle cache: " + srg)) {
            return;
        }
        ZipFile zip = new ZipFile(srg);
        try {
            for (String[] t : targets) {
                ZipEntry entry = zip.getEntry(t[0].replace('.', '/') + ".class");
                byte[] bytes = entry == null ? null : read(zip.getInputStream(entry));
                check(c, "SRG " + t[0], bytes == null ? null : DistortionTransformer.patchForTest(t[0], bytes), t);
            }
        } finally {
            zip.close();
        }
    }

    private static void check(Check c, String what, byte[] patched, String[] t) {
        if (!c.ok(patched != null, what + " was read")) {
            return;
        }
        ClassNode node = new ClassNode();
        new ClassReader(patched).accept(node, 0);
        int hooks = 0;
        for (MethodNode m : node.methods) {
            int here = 0;
            for (org.objectweb.asm.tree.AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) {
                if (i instanceof org.objectweb.asm.tree.MethodInsnNode && t[1].equals(((org.objectweb.asm.tree.MethodInsnNode) i).name)) {
                    here++;
                }
            }
            if (here > 0) {
                c.ok(m.name.equals(t[2]) || m.name.equals(t[3]), what + ": the hook is in " + t[2] + ", found in " + m.name);
                hooks += here;
            }
            try {
                new Analyzer<org.objectweb.asm.tree.analysis.BasicValue>(new BasicVerifier()).analyze(node.name, m);
            } catch (Exception e) {
                c.fail(what + "." + m.name + " fails ASM's stack check: " + e);
            }
        }
        c.eq(1, hooks, what + ": calls to Look116." + t[1]);
    }

    private static final String[][] LANG = {
            {"options.entityDistanceScaling", "Entity Distance"},
            {"options.screenEffectScale", "Distortion Effects"},
            {"options.fovEffectScale", "FOV Effects"},
            {"debug.gamemodes.help", "F3 + F4 = Open game mode switcher"},
            {"options.screenEffectScale.tooltip", null},
    };

    /** Vanilla's own keys as 1.16.5 words them: Core's vanilla text (vanilla_text/), newest version wins. */
    private static final String[][] VANILLA = {
            {"deathScreen.title", "You Died!"},
            {"key.swapHands", "Swap Item With Offhand"},
            {"itemGroup.hotbar", "Saved Hotbars"},
            {"multiplayer.status.client_out_of_date", "Incompatible version!"},
            {"debug.creative_spectator.help", "F3 + N = Cycle previous gamemode <-> spectator"},
            {"multiplayerWarning.header", "Caution: Third-Party Online Play"},
    };

    private static final String[] LANGUAGES = {"de_de", "es_ar", "es_es", "es_mx", "es_uy", "es_ve", "fr_fr", "it_it", "ja_jp",
            "ko_kr", "nl_nl", "pl_pl", "pt_br", "ru_ru", "tr_tr", "uk_ua", "zh_cn", "zh_tw"};

    private static void lang(Check c) throws IOException {
        Map<String, String> en = langFile(CORE, "lang", "en_us");
        Map<String, String> ven = langFile(CORE, "look/1.16/vanilla_text", "en_us");
        Map<String, String> own = langFile(ID, "lang", "en_us");
        for (String[] kv : LANG) {
            c.ok(kv[1] == null ? en.containsKey(kv[0]) : kv[1].equals(en.get(kv[0])), "Core's en_us " + kv[0] + ": " + en.get(kv[0]));
            c.ok(!own.containsKey(kv[0]), kv[0] + " left this mod's lang");
        }
        for (String[] kv : VANILLA) {
            c.eq(kv[1], ven.get(kv[0]), "vanilla_text en_us " + kv[0]);
            c.ok(!en.containsKey(kv[0]) && !own.containsKey(kv[0]), kv[0] + " is in no mod's own lang (load order would decide it)");
        }
        for (String code : LANGUAGES) {
            Map<String, String> l = langFile(CORE, "lang", code);
            Map<String, String> v = langFile(CORE, "look/1.16/vanilla_text", code);
            int have = 0;
            for (String[] kv : LANG) {
                if (l.get(kv[0]) != null && !l.get(kv[0]).isEmpty()) {
                    have++;
                }
            }
            for (String[] kv : VANILLA) {
                if (v.get(kv[0]) != null && !v.get(kv[0]).isEmpty()) {
                    have++;
                }
            }
            c.eq(LANG.length + VANILLA.length, have, code + " has the 1.16 option and F3 keys, and 1.16.5's vanilla text");
            c.eq(ven.size(), v.size(), code + "'s vanilla text has every key");
        }
    }

    // ------------------------------------------------------------------------------------------

    private static Map<String, String> langFile(String namespace, String folder, String code) throws IOException {
        Map<String, String> out = new HashMap<String, String>();
        for (String line : lines(new ResourceLocation(namespace, folder + "/" + code + ".lang"))) {
            int eq = line.indexOf('=');
            if (eq > 0 && !line.startsWith("#")) {
                out.put(line.substring(0, eq), line.substring(eq + 1));
            }
        }
        return out;
    }

    private static List<String> lines(ResourceLocation rl) throws IOException {
        return lines("/assets/" + rl.getNamespace() + "/" + rl.getPath());
    }

    private static List<String> lines(String path) throws IOException {
        InputStream in = LookFeelSelfTest.class.getResourceAsStream(path);
        if (in == null) {
            throw new IOException("not on the classpath: " + path);
        }
        List<String> out = new ArrayList<String>();
        BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        try {
            String line;
            while ((line = r.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    out.add(line);
                }
            }
        } finally {
            r.close();
        }
        return out;
    }

    private static int[] pngSize(ResourceLocation rl) throws IOException {
        InputStream in = LookFeelSelfTest.class.getResourceAsStream("/assets/" + rl.getNamespace() + "/" + rl.getPath());
        if (in == null) {
            return null;
        }
        byte[] b = read(in);
        if (b.length < 24 || b[1] != 'P' || b[2] != 'N' || b[3] != 'G') {
            return null;
        }
        return new int[] {readInt(b, 16), readInt(b, 20)};
    }

    private static int readInt(byte[] b, int at) {
        return (b[at] & 0xFF) << 24 | (b[at + 1] & 0xFF) << 16 | (b[at + 2] & 0xFF) << 8 | (b[at + 3] & 0xFF);
    }

    private static byte[] classBytes(String name) throws IOException {
        InputStream in = LookFeelSelfTest.class.getResourceAsStream("/" + name.replace('.', '/') + ".class");
        return in == null ? null : read(in);
    }

    private static byte[] read(InputStream in) throws IOException {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        } finally {
            in.close();
        }
    }
}
