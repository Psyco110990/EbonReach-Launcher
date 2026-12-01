package com.ebonreach.launcher;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LauncherTest {

    @Test
    void unsafeManifestPathsAreRejected() {
        for (String bad : new String[]{"../x.dll", "a/../../x", "/etc/x", "\\x", "C:/Windows/x.dll", "a\u0000b", ""})
            assertThrows(IllegalStateException.class, () -> Patcher.checkSafePath(bad), bad);
        assertDoesNotThrow(() -> Patcher.checkSafePath("Config/game.cfg"));
        assertDoesNotThrow(() -> Patcher.checkSafePath("optional/dxvk/d3d9.dll"));
    }

    @Test
    void resolveInsideStaysInTheInstallFolder() {
        Path root = Path.of("client").toAbsolutePath().normalize();
        assertTrue(Patcher.resolveInside(root, "Skins/a.zip").startsWith(root));
        assertThrows(IllegalStateException.class, () -> Patcher.resolveInside(root, "x/../../y"));
    }

    @Test
    void downloadPathsAreUrlEncoded() {
        assertEquals("Skins/My%20File.zip", Patcher.encodePath("Skins/My File.zip"));
        assertEquals("a/b%231%25%2B%5B1%5D.dat", Patcher.encodePath("a/b#1%+[1].dat"));
        assertEquals("sb.exe", Patcher.encodePath("sb.exe"));
    }

    @Test
    void launcherLinkMustBeAWebPage() throws Exception {
        ObjectMapper om = new ObjectMapper();
        assertNull(Patcher.parseLauncherInfo(om.readTree("{\"launcher\":{\"version\":\"9\",\"url\":\"file:///C:/x.exe\"}}")));
        assertNull(Patcher.parseLauncherInfo(om.readTree("{\"launcher\":{\"version\":\"9\"}}")));
        assertNull(Patcher.parseLauncherInfo(om.readTree("{}")));
        Patcher.LauncherInfo li = Patcher.parseLauncherInfo(om.readTree(
                "{\"launcher\":{\"version\":\"0.4.0\",\"url\":\"https://example.org/#download\",\"notes\":\"n\"}}"));
        assertNotNull(li);
        assertEquals("0.4.0", li.version());
    }

    @Test
    void versionsCompareNumberByNumber() {
        assertTrue(Version.isNewer("0.10.0", "0.9.2"));
        assertTrue(Version.isNewer("0.3.1", "0.3.0"));
        assertFalse(Version.isNewer("0.3.0", "0.3.0"));
        assertFalse(Version.isNewer("0.3", "0.3.0"));
        assertFalse(Version.isNewer("junk", "0.1.0"));
        assertTrue(Version.isNewer("1.0.0-beta", "0.9.9"));
    }

    @Test
    void relativeInstallFolderUsesTheLauncherFolder() {
        Config c = new Config();
        c.installDir = "client";
        assertEquals(Config.baseDir().resolve("client").toAbsolutePath(), c.installPath());
        c.installDir = Path.of("elsewhere").toAbsolutePath().toString();
        assertEquals(Path.of("elsewhere").toAbsolutePath(), c.installPath());
    }
}
