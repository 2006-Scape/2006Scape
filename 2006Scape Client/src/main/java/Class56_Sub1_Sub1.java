import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Receiver;
import javax.sound.midi.Sequence;
import javax.sound.midi.Sequencer;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.Soundbank;
import javax.sound.midi.Synthesizer;

final class Class56_Sub1_Sub1 extends Class56_Sub1 implements Receiver
{
    private static final Object MIDI_LOCK = new Object();
    private static final Object RECEIVER_LOCK = new Object();
    private static Receiver aReceiver1850 = null;
    private static Sequencer aSequencer1851 = null;
    private static Synthesizer aSynthesizer = null;

    final void method827(int i, byte[] is, int i_0_, boolean bool) {
        synchronized (MIDI_LOCK) {
            if (aSequencer1851 != null && aSequencer1851.isOpen() && is != null && is.length > 0) {
                try {
                    if (aSequencer1851.isRunning()) {
                        aSequencer1851.stop();
                    }
                    method838(-1L);
                    Sequence sequence = MidiSystem.getSequence(new ByteArrayInputStream(is));
                    aSequencer1851.setSequence(sequence);
                    aSequencer1851.setTickPosition(0);
                    aSequencer1851.setLoopCount(!bool ? 0 : Sequencer.LOOP_CONTINUOUSLY);
                    method840(i, -1L);
                    aSequencer1851.start();
                } catch (Exception exception) {
                    System.err.println("MIDI playback error: " + exception.getMessage());
                }
            }
        }
    }

    final void method833() {
        synchronized (MIDI_LOCK) {
            if (aSequencer1851 != null && aSequencer1851.isOpen()) {
                try {
                    if (aSequencer1851.isRunning()) {
                        aSequencer1851.stop();
                    }
                    method838(-1L);
                } catch (Exception ignored) {
                }
            }
        }
    }

    @Override
    final void setLoop(boolean loop, boolean restartIfStopped) {
        synchronized (MIDI_LOCK) {
            if (aSequencer1851 != null && aSequencer1851.isOpen()) {
                aSequencer1851.setLoopCount(loop ? Sequencer.LOOP_CONTINUOUSLY : 0);
                if (restartIfStopped && !aSequencer1851.isRunning() && aSequencer1851.getSequence() != null) {
                    aSequencer1851.setTickPosition(0);
                    aSequencer1851.start();
                }
            }
        }
    }

    public final void send(MidiMessage midimessage, long l) {
        synchronized (RECEIVER_LOCK) {
            if (aReceiver1850 == null || midimessage == null) {
                return;
            }
            byte[] is = midimessage.getMessage();
            if (is.length < 3 || !method837(is[0], is[1], is[2], l)) {
                aReceiver1850.send(midimessage, l);
            }
        }
    }

    private static Soundbank loadCustomSoundbank() {
        String cacheDir = Signlink.findcachedir();
        String[] fileCandidates = {
            cacheDir + "soundfont.sf2",
            cacheDir + "TimGM6mb.sf2",
            "soundfont.sf2",
            "TimGM6mb.sf2"
        };
        for (String path : fileCandidates) {
            File file = new File(path);
            if (file.isFile() && file.canRead()) {
                try {
                    return MidiSystem.getSoundbank(file);
                } catch (Exception ignored) {
                }
            }
        }
        String[] resourceCandidates = {"/soundfont.sf2", "/TimGM6mb.sf2"};
        for (String res : resourceCandidates) {
            try (InputStream in = Class56_Sub1_Sub1.class.getResourceAsStream(res)) {
                if (in != null) {
                    return MidiSystem.getSoundbank(in);
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    Class56_Sub1_Sub1() {
        synchronized (MIDI_LOCK) {
            try {
                Soundbank customBank = loadCustomSoundbank();
                if (customBank != null) {
                    aSynthesizer = MidiSystem.getSynthesizer();
                    aSynthesizer.open();
                    if (aSynthesizer.isSoundbankSupported(customBank)) {
                        Soundbank def = aSynthesizer.getDefaultSoundbank();
                        if (def != null) {
                            aSynthesizer.unloadAllInstruments(def);
                        }
                        aSynthesizer.loadAllInstruments(customBank);
                    }
                    aReceiver1850 = aSynthesizer.getReceiver();
                } else {
                    aReceiver1850 = MidiSystem.getReceiver();
                }
                aSequencer1851 = MidiSystem.getSequencer(false);
                aSequencer1851.getTransmitter().setReceiver(this);
                aSequencer1851.open();
                method838(-1L);
            } catch (Exception exception) {
                closeResources();
                Game.method790();
            }
        }
    }

    private static void closeResources() {
        if (aSequencer1851 != null) {
            try {
                if (aSequencer1851.isRunning()) {
                    aSequencer1851.stop();
                }
            } catch (Exception ignored) {
            }
            try {
                aSequencer1851.close();
            } catch (Exception ignored) {
            }
            aSequencer1851 = null;
        }
        synchronized (RECEIVER_LOCK) {
            if (aReceiver1850 != null) {
                try {
                    aReceiver1850.close();
                } catch (Exception ignored) {
                }
                aReceiver1850 = null;
            }
            if (aSynthesizer != null) {
                try {
                    aSynthesizer.close();
                } catch (Exception ignored) {
                }
                aSynthesizer = null;
            }
        }
    }

    final void method828() {
        synchronized (MIDI_LOCK) {
            closeResources();
        }
    }

    public final void close() {
        /* empty */
    }

    final void method831(int i) {
        synchronized (MIDI_LOCK) {
            if (aSequencer1851 != null && aReceiver1850 != null) {
                method840(i, -1L);
            }
        }
    }

    final void method830(int i, int i_2_) {
        synchronized (MIDI_LOCK) {
            if (aSequencer1851 != null && aReceiver1850 != null) {
                method835(i_2_, i, -1L);
            }
        }
    }

    final void method836(int i, int i_5_, int i_6_, long l) {
        synchronized (RECEIVER_LOCK) {
            if (aReceiver1850 == null) {
                return;
            }
            try {
                ShortMessage shortmessage = new ShortMessage();
                shortmessage.setMessage(i, i_5_, i_6_);
                aReceiver1850.send(shortmessage, l);
            } catch (InvalidMidiDataException invalidmididataexception) {
                /* empty */
            }
        }
    }

    final void method832(int i) {
        if (i > -90) {
            method833();
        }
    }
}
