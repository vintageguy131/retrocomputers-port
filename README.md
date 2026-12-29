# RetroComputers for NeoForge 26.4.1 (early alpha)

A port of [RetroComputers](https://github.com/dblsaiko/retrocomputers) by 2xsaiko, MIT licensed.
The computer, terminal, disk drive and disks work. Other parts of the mod are not ported yet.

## Install

1. Back up your world, or try it on a copy first.
2. Open this repository's **Actions** tab, pick the newest successful **Build** run and
   download **retrocomputers-jar**.
3. Unzip it and put the `.jar` in your `mods` folder (NeoForge for Minecraft 26.4.1).

## Use

1. Place a computer, with a terminal and a disk drive touching it (or touching each other).
2. Right-click the disk drive with a FORTH boot disk.
3. Right-click the computer to switch it on. Sneak and right-click to restart it.
4. Right-click the terminal to see the screen and type.

Everything is in the **RetroComputers** creative tab. In survival, the recipes follow the
original mod, except that redstone dust stands in for ribbon cable for now.

## Status

- [x] 65EL02 processor converted to Java
- [x] Computer, terminal, disk drive, system disks and floppy disk
- [x] Tested on a real NeoForge server (boots FORTH, survives a reload)
- [ ] Ribbon cable and redstone port
- [ ] From version 3.0.2: 8K RAM module and backplane
- [ ] From version 3.0.2: wireless transceiver, sortron, retinal scanner, analog redstone port
- [ ] Disk drive sounds
