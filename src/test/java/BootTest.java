import java.io.IOException;
import java.io.InputStream;
import net.dblsaiko.retrocomputers.core.ComputerCore;
import net.dblsaiko.retrocomputers.core.DiskDriveCore;
import net.dblsaiko.retrocomputers.core.ImageDisk;
import net.dblsaiko.retrocomputers.core.TerminalCore;

/** Boots each FORTH system disk on a simulated computer and types a sum into it. */
public class BootTest {
    static byte[] resource(String name) throws IOException {
        try (InputStream in = BootTest.class.getResourceAsStream("/data/retrocomputers/" + name)) {
            return in.readAllBytes();
        }
    }

    static String screenText(TerminalCore t) {
        StringBuilder out = new StringBuilder();
        for (int y = 0; y < TerminalCore.HEIGHT; y++) {
            StringBuilder line = new StringBuilder();
            for (int x = 0; x < TerminalCore.WIDTH; x++) {
                int c = t.screen[x + y * TerminalCore.WIDTH] & 0x7F;
                line.append(c >= 32 && c < 127 ? (char) c : ' ');
            }
            String s = line.toString().stripTrailing();
            if (!s.isEmpty()) out.append(s).append('\n');
        }
        return out.toString();
    }

    public static void main(String[] args) throws IOException {
        boolean allOk = true;
        for (String name : new String[]{"forth", "minforth", "extforth"}) {
            TerminalCore terminal = new TerminalCore(resource("charset.bin"));
            DiskDriveCore drive = new DiskDriveCore();
            ImageDisk disk = new ImageDisk(resource("disks/" + name + ".img"));
            ComputerCore computer = new ComputerCore(resource("bootldr.bin"),
                    id -> id == terminal.busId ? terminal : id == drive.busId ? drive : null);
            computer.cpu.running = true;

            String typed = "2 3 + .\r";
            int next = 0;
            for (int tick = 0; tick < 4000; tick++) {
                computer.tick();
                drive.tick(disk);
                terminal.tick();
                if (tick > 2000 && tick % 5 == 0 && next < typed.length()) {
                    if (terminal.pushKey(typed.charAt(next))) next++;
                }
            }
            String text = screenText(terminal);
            boolean ok = text.matches("(?s).*2 3 \\+ \\.\\s+5.*");
            allOk &= ok;
            System.out.println("=== " + name + ": " + (ok ? "PASS" : "FAIL")
                    + " (running=" + computer.cpu.running + ", invalid=" + computer.cpu.error
                    + ", pc=" + Integer.toHexString(computer.cpu.pc()) + ")");
            System.out.print(text);
        }
        if (!allOk) System.exit(1);
    }
}
