import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import net.dblsaiko.retrocomputers.core.ComputerCore;
import net.dblsaiko.retrocomputers.core.DiskDriveCore;
import net.dblsaiko.retrocomputers.core.FileDisk;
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
        allOk &= report("user disk", userDiskKeepsData());
        allOk &= report("save and load", savedComputerCarriesOn());
        if (!allOk) System.exit(1);
    }

    static boolean report(String name, boolean ok) {
        System.out.println("=== " + name + ": " + (ok ? "PASS" : "FAIL"));
        return ok;
    }

    static boolean userDiskKeepsData() throws IOException {
        Path folder = Files.createTempDirectory("rcdisks");
        Path file = folder.resolve("disk");
        String[] label = {"Disk"};
        FileDisk disk = new FileDisk(file, "serial", () -> label[0], name -> label[0] = name);
        byte[] data = new byte[128];
        Arrays.fill(data, (byte) 7);
        boolean ok = disk.read(0) == null;
        ok &= disk.write(3, data) && Files.size(file) == 4 * 128;
        ok &= Arrays.equals(disk.read(3), data);
        ok &= Arrays.equals(disk.read(1), new byte[128]);
        ok &= disk.write(3, new byte[128]) && Files.size(file) == 0; // blank end is trimmed
        ok &= !disk.write(2048, data);
        disk.setLabel("notes");
        ok &= disk.label().equals("notes");
        Files.delete(file);
        Files.delete(folder);
        return ok;
    }

    /** Boot part of the way, move everything into a new computer as a world reload would, and finish. */
    static boolean savedComputerCarriesOn() throws IOException {
        TerminalCore terminal = new TerminalCore(resource("charset.bin"));
        DiskDriveCore drive = new DiskDriveCore();
        ImageDisk disk = new ImageDisk(resource("disks/forth.img"));
        byte[] rom = resource("bootldr.bin");
        java.util.function.IntFunction<net.dblsaiko.retrocomputers.core.BusDevice> bus =
                id -> id == terminal.busId ? terminal : id == drive.busId ? drive : null;
        ComputerCore computer = new ComputerCore(rom, bus);
        computer.cpu.running = true;

        String typed = "2 3 + .\r";
        int next = 0;
        for (int tick = 0; tick < 4000; tick++) {
            if (tick % 7 == 0) {
                ComputerCore copy = new ComputerCore(rom, bus);
                System.arraycopy(computer.memory, 0, copy.memory, 0, copy.memory.length);
                copy.cpu.load(computer.cpu.save());
                copy.restoreBus(computer.targetBus(), computer.allowWrite());
                computer = copy;
            }
            computer.tick();
            drive.tick(disk);
            terminal.tick();
            if (tick > 2000 && tick % 5 == 0 && next < typed.length()) {
                if (terminal.pushKey(typed.charAt(next))) next++;
            }
        }
        return screenText(terminal).matches("(?s).*2 3 \\+ \\.\\s+5.*");
    }
}
