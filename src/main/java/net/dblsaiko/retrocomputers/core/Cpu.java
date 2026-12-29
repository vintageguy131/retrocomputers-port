package net.dblsaiko.retrocomputers.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * 65EL02 processor, a line-for-line Java translation of Processor.kt from
 * RetroComputers 4.x by 2xsaiko (MIT). Oddities of the original are kept on
 * purpose so that existing programs behave the same.
 */
public final class Cpu {
    public static final int C = 0, Z = 1, I = 2, D = 3, X = 4, M = 5, V = 6, N = 7, E = 8;

    private final CpuHost host;

    private int rB, rI, sp, rp, pc, resetAddr, brkAddr;
    private int rawA, rawD, rawX, rawY;
    private final boolean[] flags = new boolean[9];
    private int busOffset;
    private boolean busEnabled;

    public boolean running;
    public boolean timeout;
    public boolean error;
    public boolean waiting;
    public boolean stopped;

    public Cpu(CpuHost host, byte[] bootloader) {
        this.host = host;
        coldBoot(bootloader);
    }

    /** Power-cycle: put the boot loader back in memory and point at it. Leaves the processor stopped. */
    public void coldBoot(byte[] bootloader) {
        for (int i = 0; i < 0x100; i++) host.memStore(i + 0x400, bootloader[i] & 0xFF);
        resetAddr = 0x0400;
        brkAddr = 0x2000;
        busOffset = 0;
        busEnabled = false;
        running = false;
        timeout = false;
        error = false;
        waiting = false;
        stopped = false;
        pc = resetAddr;
        reset();
    }

    public void reset() {
        a(0);
        rB = 0;
        x(0);
        y(0);
        rI = 0;
        d(0);
        unpack(0);
        flags[E] = true;
        flags[M] = true;
        flags[X] = true;
        sp = 0x01FF;
        rp = 0x02FF;
    }

    /** Restart from the reset address, keeping memory as it is. */
    public void warmBoot() {
        reset();
        pc = resetAddr;
    }

    public int pc() {
        return pc;
    }

    // Accumulator and index registers are 8 or 16 bits wide depending on M and X

    private int a() {
        return rawA & (flags[M] ? 0xFF : 0xFFFF);
    }

    private void a(int v) {
        rawA = v & 0xFFFF;
    }

    private int d() {
        return rawD & (flags[M] ? 0xFF : 0xFFFF);
    }

    private void d(int v) {
        rawD = v & 0xFFFF;
    }

    private int x() {
        return rawX & (flags[X] ? 0xFF : 0xFFFF);
    }

    private void x(int v) {
        rawX = v & 0xFFFF;
    }

    private int y() {
        return rawY & (flags[X] ? 0xFF : 0xFFFF);
    }

    private void y(int v) {
        rawY = v & 0xFFFF;
    }

    private void setPc(int v) {
        pc = v & 0xFFFF;
    }

    private void setRI(int v) {
        rI = v & 0xFFFF;
    }

    public void next() {
        stopped = false;
        waiting = false;
        int insn = pc1();
        switch (insn) {
            case 0x00 -> { // brk
                push2(pc);
                push1(pack());
                pc = brkAddr;
            }
            case 0x01 -> ora(pc2IX()); // ora (ind, x)
            case 0x02 -> { // nxt
                pc = peek2(rI);
                setRI(rI + 2);
            }
            case 0x03 -> ora(peekM(pc1S()));
            case 0x04 -> tsb(peekM(pc1()));
            case 0x05 -> ora(peekM(pc1()));
            case 0x08 -> push1(pack() & 0xFF); // php
            case 0x09 -> ora(pcM());
            case 0x0B -> pushr2(rI); // rhi
            case 0x0F -> mul(peekM(pc1()));
            case 0x18 -> flags[C] = false; // clc
            case 0x1A -> { // inc a
                a(a() + 1);
                sNZ(a());
            }
            case 0x20 -> { // jsr abs
                int addr = pc2();
                push2(pc);
                pc = addr;
            }
            case 0x22 -> { // ent
                pushr2(rI);
                setRI(pc + 2);
                pc = pc2();
            }
            case 0x23 -> and(peekM(pc1S()));
            case 0x28 -> setFlags(pop1()); // plp
            case 0x2A -> a(rol(a()));
            case 0x2B -> { // rli
                setRI(popr2());
                sNXZ(rI);
            }
            case 0x30 -> bra(pc1(), flags[N]);
            case 0x38 -> flags[C] = true; // sec
            case 0x3A -> { // dec a
                a(a() - 1);
                sNZ(a());
            }
            case 0x3D -> and(peekM(pc2X()));
            case 0x3F -> mul(peekM(pc2X()));
            case 0x42 -> { // nxa
                a(peekM(rI));
                setRI(rI + (flags[M] ? 1 : 2));
            }
            case 0x43 -> eor(pc1S());
            case 0x45 -> eor(peekM(pc1()));
            case 0x48 -> pushM(a());
            case 0x49 -> eor(pcM());
            case 0x4B -> pushrM(a());
            case 0x4C -> pc = pc2();
            case 0x50 -> bra(pc1(), !flags[V]);
            case 0x5A -> pushX(y());
            case 0x5B -> pushrX(y());
            case 0x5C -> { // txi
                setRI(x());
                sNXZ(x());
            }
            case 0x60 -> pc = pop2(); // rts
            case 0x63 -> adc(peekM(pc1S()));
            case 0x64 -> stz(pc1());
            case 0x65 -> adc(peekM(pc1()));
            case 0x68 -> { // pla
                a(popM());
                sNZ(a());
            }
            case 0x69 -> adc(pcM());
            case 0x6A -> a(ror(a()));
            case 0x6B -> { // rla
                a(poprM());
                sNZ(a());
            }
            case 0x6D -> adc(peekM(pc2()));
            case 0x70 -> bra(pc1(), flags[V]);
            case 0x74 -> stz(pc1X());
            case 0x7A -> { // ply
                y(popX());
                sNXZ(y());
            }
            case 0x7B -> { // rly
                y(poprX());
                sNXZ(y());
            }
            case 0x7C -> pc = pc2IX(); // jmp (ind, x)
            case 0x7D -> adc(peekM(pc2X()));
            case 0x7F -> div(peekM(pc2X()));
            case 0x80 -> bra(pc1(), true);
            case 0x84 -> sty(pc1());
            case 0x85 -> sta(pc1());
            case 0x86 -> stx(pc1());
            case 0x88 -> { // dey
                y(y() - 1);
                sNXZ(y());
            }
            case 0x89 -> { // bit #
                int acc = a();
                flags[Z] = (acc & pcM()) == 0;
            }
            case 0x8A -> { // txa
                a(x());
                sNZ(a());
            }
            case 0x8B -> { // txr
                rp = x();
                sNXZ(x());
            }
            case 0x8C -> sty(pc2());
            case 0x8D -> sta(pc2());
            case 0x8E -> stx(pc2());
            case 0x90 -> bra(pc1(), !flags[C]);
            case 0x91 -> sta(pc2IY());
            case 0x92 -> sta(pc2I());
            case 0x93 -> sta(pc2ISY());
            case 0x94 -> sty(pc1X());
            case 0x95 -> sta(pc1X());
            case 0x98 -> a(y()); // tya
            case 0x99 -> sta(pc2Y());
            case 0x9A -> sp = x(); // txs
            case 0x9C -> stz(pc2());
            case 0x9D -> sta(pc2X());
            case 0x9E -> stz(pc2X());
            case 0x9F -> { // sea
                d(0);
                if ((flags[M] && (byte) a() < 0) || (!flags[M] && (short) a() < 0)) d(maskM());
            }
            case 0xA0 -> ldy(pcX());
            case 0xA2 -> ldx(pcX());
            case 0xA3 -> lda(peekM(pc1S()));
            case 0xA5 -> lda(peekM(pc1()));
            case 0xA7 -> lda(peekM(pc1R()));
            case 0xA8 -> { // tay
                y(a());
                sNXZ(y());
            }
            case 0xA9 -> lda(pcM());
            case 0xAA -> { // tax
                x(a());
                sNXZ(x());
            }
            case 0xAD -> lda(peekM(pc2()));
            case 0xAE -> ldx(peekM(pc2()));
            case 0xB0 -> bra(pc1(), flags[C]);
            case 0xB1 -> lda(peekM(pc2IY()));
            case 0xB3 -> lda(peekM(pc2ISY()));
            case 0xB9 -> lda(peekM(pc2Y()));
            case 0xBA -> { // tsx
                x(sp);
                sNXZ(x());
            }
            case 0xBD -> lda(peekM(pc2X()));
            case 0xC0 -> { // cpy #
                int reg = y();
                sNXZC(reg - pcX());
            }
            case 0xC2 -> rep(pc1());
            case 0xC3 -> {
                int acc = a();
                sNZC(acc - peekM(pc1S()));
            }
            case 0xC6 -> dec(pc1());
            case 0xC8 -> { // iny
                y(y() + 1);
                sNXZ(y());
            }
            case 0xC9 -> {
                int acc = a();
                sNZC(acc - pcM());
            }
            case 0xCA -> { // dex
                x(x() - 1);
                sNXZ(x());
            }
            case 0xCB -> { // wai
                timeout = true;
                waiting = true;
            }
            case 0xCF -> d(popM()); // pld
            case 0xD0 -> bra(pc1(), !flags[Z]);
            case 0xDA -> pushX(x());
            case 0xDB -> { // stp
                running = false;
                stopped = true;
            }
            case 0xDC -> { // tix
                x(rI);
                sNXZ(x());
            }
            case 0xDD -> {
                int acc = a();
                sNZC(acc - peekM(pc2X()));
            }
            case 0xDE -> dec(pc2X());
            case 0xDF -> pushM(d()); // phd
            case 0xE2 -> sep(pc1());
            case 0xE3 -> sbc(peekM(pc1S()));
            case 0xE6 -> inc(pc1());
            case 0xEB -> { // xba
                if (flags[M]) {
                    int b = rB;
                    rB = a() & 0xFF;
                    a(b);
                } else {
                    int lo = a() << 8;
                    int hi = (a() >> 8) & 0xFF;
                    a(lo | hi);
                }
            }
            case 0xEE -> inc(pc2());
            case 0xEF -> mmu(pc1());
            case 0xF0 -> bra(pc1(), flags[Z]);
            case 0xFA -> { // plx
                x(popX());
                sNXZ(x());
            }
            case 0xFB -> { // xce
                if (flags[C] != flags[E]) {
                    if (flags[C]) {
                        flags[C] = false;
                        flags[E] = true;
                        flags[X] = true;
                        if (!flags[M]) rB = (a() >> 8) & 0xFF;
                        flags[M] = true;
                    } else {
                        flags[C] = true;
                        flags[E] = false;
                    }
                }
            }
            case 0xFE -> inc(pc2X());
            default -> error = true;
        }
    }

    // Read from PC

    private int pc1() {
        setPc(pc + 1);
        return peek1(((pc - 1) & 0xFFFF));
    }

    private int pc2() {
        int lo = pc1();
        return lo | (pc1() << 8);
    }

    private int pc2X() {
        int base = pc2();
        return us(base + x());
    }

    private int pc2Y() {
        int base = pc2();
        return us(base + y());
    }

    private int pc1S() {
        return us(pc1() + sp);
    }

    private int pc1R() {
        return us(pc1() + rp);
    }

    private int pcM() {
        return flags[M] ? pc1() : pc2();
    }

    private int pcX() {
        return flags[X] ? pc1() : pc2();
    }

    private int pc1X() {
        int base = pc1();
        return uX(base + x());
    }

    private int pc2I() {
        return peek2(pc2());
    }

    private int pc2IX() {
        int base = pc2();
        return peek2(base + x());
    }

    private int pc2IY() {
        int base = peek2(pc2());
        return us(base + y());
    }

    private int pc2ISY() {
        int base = peek2(pc1S());
        return us(base + y());
    }

    // Memory and bus access

    private boolean inBusWindow(int addr) {
        int a = addr & 0xFFFF;
        return busEnabled && a >= busOffset && a <= busOffset + 0xFF;
    }

    private int peek1(int addr) {
        if (inBusWindow(addr)) {
            BusDevice bus = host.bus();
            if (bus == null) {
                timeout = true;
                return 0;
            }
            return bus.read((addr - busOffset) & 0xFF) & 0xFF;
        }
        return host.memRead(addr & 0xFFFF) & 0xFF;
    }

    private int peek2(int addr) {
        int lo = peek1(addr);
        return lo | (peek1(addr + 1) << 8);
    }

    private int peekM(int addr) {
        return flags[M] ? peek1(addr) : peek2(addr);
    }

    private void poke1(int addr, int b) {
        if (inBusWindow(addr)) {
            BusDevice bus = host.bus();
            if (bus == null) timeout = true;
            else bus.store((addr - busOffset) & 0xFF, b & 0xFF);
        } else {
            host.memStore(addr & 0xFFFF, b & 0xFF);
        }
    }

    private void poke2(int addr, int s) {
        poke1(addr, s);
        poke1(addr + 1, s >> 8);
    }

    private void pokeM(int addr, int s) {
        if (flags[M]) poke1(addr, s);
        else poke2(addr, s);
    }

    private void pokeX(int addr, int s) {
        if (flags[X]) poke1(addr, s);
        else poke2(addr, s);
    }

    // Parameter stack

    private void push1(int b) {
        poke1(sp, b);
        sp = (sp - 1) & 0xFFFF;
    }

    private void push2(int s) {
        push1(s >> 8);
        push1(s);
    }

    private void pushM(int s) {
        if (flags[M]) push1(s);
        else push2(s);
    }

    private void pushX(int s) {
        if (flags[X]) push1(s);
        else push2(s);
    }

    private int pop1() {
        sp = (sp + 1) & 0xFFFF;
        return peek1(sp);
    }

    private int pop2() {
        int lo = pop1();
        return lo | (pop1() << 8);
    }

    private int popM() {
        return flags[M] ? pop1() : pop2();
    }

    private int popX() {
        return flags[X] ? pop1() : pop2();
    }

    // Return stack

    private void pushr1(int b) {
        poke1(rp, b);
        rp = (rp - 1) & 0xFFFF;
    }

    private void pushr2(int s) {
        pushr1(s >> 8);
        pushr1(s);
    }

    private void pushrM(int s) {
        if (flags[M]) pushr1(s);
        else pushr2(s);
    }

    private void pushrX(int s) {
        if (flags[X]) pushr1(s);
        else pushr2(s);
    }

    private int popr1() {
        rp = (rp + 1) & 0xFFFF;
        return peek1(rp);
    }

    private int popr2() {
        int lo = popr1();
        return lo | (popr1() << 8);
    }

    private int poprM() {
        return flags[M] ? popr1() : popr2();
    }

    private int poprX() {
        return flags[X] ? popr1() : popr2();
    }

    // Masks and flag helpers

    private int maskM() {
        return flags[M] ? 0xFF : 0xFFFF;
    }

    private int negM() {
        return flags[M] ? 0x80 : 0x8000;
    }

    private int negX() {
        return flags[X] ? 0x80 : 0x8000;
    }

    private void sNZ(int v) {
        int s = uM(v);
        flags[Z] = s == 0;
        flags[N] = (s & negM()) != 0;
    }

    private void sNXZ(int v) {
        int s = uX(v);
        flags[Z] = s == 0;
        flags[N] = (s & negX()) != 0;
    }

    private void sNZC(int s) {
        flags[C] = sM(s) >= 0;
        sNZ(s);
    }

    private void sNXZC(int s) {
        flags[C] = sX(s) >= 0;
        sNXZ(s);
    }

    private static int us(int i) {
        return i & 0xFFFF;
    }

    private int sM(int i) {
        return flags[M] ? (byte) i : (short) i;
    }

    private int sX(int i) {
        return flags[X] ? (byte) i : (short) i;
    }

    private int uM(int i) {
        return i & (flags[M] ? 0xFF : 0xFFFF);
    }

    private int uX(int i) {
        return i & (flags[X] ? 0xFF : 0xFFFF);
    }

    // BCD

    private static int toBCD(int s) {
        return us(Integer.parseInt(Integer.toString(us(s)), 16));
    }

    private int fromBCD(int s) {
        try {
            return us(Integer.parseInt(Integer.toHexString(us(s))));
        } catch (NumberFormatException e) {
            error = true;
            return 0;
        }
    }

    // Instructions

    private void adc(int data) {
        int i;
        if (flags[D]) {
            int av = fromBCD(a());
            int dv = fromBCD(data);
            i = toBCD(av + dv + (flags[C] ? 1 : 0));
        } else {
            i = a() + data + (flags[C] ? 1 : 0);
        }
        flags[C] = uM(i) != i;
        flags[V] = ((a() ^ data) & (a() ^ i) & negM()) != 0;
        a(i);
        sNZ(a());
    }

    private void sbc(int data) {
        adc(uM(~data));
    }

    private void inc(int addr) {
        int data = peekM(addr) + 1;
        pokeM(addr, data);
        sNZ(data);
    }

    private void dec(int addr) {
        int data = peekM(addr) - 1;
        pokeM(addr, data);
        sNZ(data);
    }

    private void mul(int data) {
        if (flags[C]) { // unsigned
            if (flags[M]) {
                int c = (a() & 0xFF) * (data & 0xFF);
                a(c);
                d(c >> 8);
                flags[N] = false;
                flags[Z] = c == 0;
                flags[V] = (c & 0xFFFF0000) != 0;
            } else {
                long c = (a() & 0xFFFFL) * (data & 0xFFFFL);
                a((int) c);
                d((int) (c >> 16));
                flags[N] = false;
                flags[Z] = c == 0;
                flags[V] = (c & 0xFFFFFFFF00000000L) != 0;
            }
        } else { // signed
            if (flags[M]) {
                int c = sM(a()) * sM(data);
                a(c);
                d(c >> 8);
                flags[N] = c < 0;
                flags[Z] = c == 0;
                flags[V] = (c & 0xFFFF0000) != 0;
            } else {
                long c = (long) sM(a()) * sM(data);
                a((int) c);
                d((int) (c >> 16));
                flags[N] = c < 0;
                flags[Z] = c == 0;
                flags[V] = (c & 0xFFFFFFFF00000000L) != 0;
            }
        }
    }

    private void div(int data) {
        if (data == 0) {
            flags[V] = true;
            a(0);
            d(0);
            sNZ(0);
            error = true;
            return;
        }
        if (flags[C]) { // unsigned
            if (flags[M]) {
                int n = (a() | (d() << 8)) & 0xFFFF;
                a(n / data);
                d(n % data);
            } else {
                long n = (a() | ((long) d() << 16)) & 0xFFFFFFFFL;
                a((int) (n / data));
                d((int) (n % data));
            }
        } else { // signed
            if (flags[M]) {
                short n = (short) (a() | (d() << 8));
                byte div = (byte) data;
                a(n / div);
                d(n % div);
            } else {
                int n = a() | (d() << 16);
                a(n / data);
                d(n % data);
            }
        }
        sNZ(a());
        flags[V] = d() != 0;
    }

    private void and(int data) {
        a(a() & data);
        sNZ(a());
    }

    private void ora(int data) {
        a(a() | data);
        sNZ(a());
    }

    private void eor(int data) {
        a(a() ^ data);
        sNZ(a());
    }

    private int rol(int data) {
        int i = us((data << 1) | (flags[C] ? 1 : 0));
        flags[C] = (data & negM()) != 0;
        sNZ(i);
        return i;
    }

    private int ror(int data) {
        int i = us((data >>> 1) | (flags[C] ? negM() : 0));
        flags[C] = (data & 1) != 0;
        sNZ(i);
        return i;
    }

    private void tsb(int data) {
        flags[Z] = (data & a()) != 0;
        a(a() | data);
    }

    private void bra(int off, boolean take) {
        if (take) setPc(pc + (byte) off);
    }

    private void stz(int addr) {
        poke1(addr, 0);
        if (!flags[M]) poke1(addr + 1, 0);
    }

    private void sta(int addr) {
        pokeM(addr, a());
    }

    private void stx(int addr) {
        pokeX(addr, x());
    }

    private void sty(int addr) {
        pokeX(addr, y());
    }

    private void lda(int data) {
        a(data);
        sNZ(a());
    }

    private void ldx(int data) {
        x(data);
        sNXZ(x());
    }

    private void ldy(int data) {
        y(data);
        sNXZ(y());
    }

    private void sep(int data) {
        setFlags(pack() | data);
    }

    private void rep(int data) {
        setFlags(pack() & ~data & 0xFFFF);
    }

    private void mmu(int op) {
        switch (op & 0xFF) {
            case 0x00 -> {
                int id = a() & 0xFF;
                if (host.targetBus() != id) timeout = true;
                host.setTargetBus(id);
            }
            case 0x80 -> a(host.targetBus());
            case 0x01 -> busOffset = a();
            case 0x81 -> a(busOffset);
            case 0x02 -> busEnabled = true;
            case 0x82 -> busEnabled = false;
            case 0x03 -> host.setAllowWrite(true);
            case 0x04 -> host.setAllowWrite(false);
            case 0x05 -> brkAddr = a();
            case 0x85 -> a(brkAddr);
            case 0x06 -> resetAddr = a();
            case 0x86 -> a(resetAddr);
            default -> error = true;
        }
    }

    private int pack() {
        int f = 0;
        for (int i = 0; i < flags.length; i++) if (flags[i]) f |= 1 << i;
        return f;
    }

    private void unpack(int f) {
        for (int i = 0; i < flags.length; i++) flags[i] = (f & (1 << i)) != 0;
    }

    private void setFlags(int b) {
        int f = b & ((1 << N) | (1 << V) | (1 << D) | (1 << I) | (1 << Z) | (1 << C));
        if (!flags[E]) {
            f |= b & (1 << X);
            boolean newM = (b & (1 << M)) != 0;
            if (flags[M] != newM) {
                if (flags[M]) a(a() | (rB << 8));
                else rB = (a() >> 8) & 0xFF;
            }
            f |= b & (1 << M);
        }
        unpack(f);
    }

    // Saving and loading

    public byte[] save() {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(1); // format version
            for (int v : new int[]{rawA, rB, rawX, rawY, rI, rawD, sp, rp, pc, resetAddr, brkAddr, pack(), busOffset}) {
                out.writeShort(v);
            }
            for (boolean v : new boolean[]{busEnabled, running, timeout, error, stopped, waiting}) {
                out.writeBoolean(v);
            }
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public void load(byte[] data) {
        if (data.length == 0 || data[0] != 1) return;
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(data, 1, data.length - 1));
            rawA = in.readUnsignedShort();
            rB = in.readUnsignedShort();
            rawX = in.readUnsignedShort();
            rawY = in.readUnsignedShort();
            rI = in.readUnsignedShort();
            rawD = in.readUnsignedShort();
            sp = in.readUnsignedShort();
            rp = in.readUnsignedShort();
            pc = in.readUnsignedShort();
            resetAddr = in.readUnsignedShort();
            brkAddr = in.readUnsignedShort();
            unpack(in.readUnsignedShort());
            busOffset = in.readUnsignedShort();
            busEnabled = in.readBoolean();
            running = in.readBoolean();
            timeout = in.readBoolean();
            error = in.readBoolean();
            stopped = in.readBoolean();
            waiting = in.readBoolean();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
