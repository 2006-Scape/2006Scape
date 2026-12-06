package org.scapegod.mobile;

import org.junit.Test;
import java.io.File;
import java.io.RandomAccessFile;
import java.util.Arrays;

import static org.junit.Assert.*;

public class ServerUiTest {
    @Test public void bankUsesServerContainerSlotsAndTwoStepAmountPackets() {
        ServerUi ui=new ServerUi();
        Stream bank=new Stream(new byte[11]);
        bank.writeWord(5382);
        bank.writeWord(1);
        bank.writeWordBigEndian(255);
        bank.buffer[5]=0;bank.buffer[6]=0;bank.buffer[7]=(byte)0xe8;bank.buffer[8]=3;
        bank.currentOffset=9;
        bank.method433(996);
        assertTrue(ui.update(53,bank.buffer));
        assertEquals(1000,ui.snapshot().items(5382)[0].quantity);
        PanelAction withdraw=PanelAction.item(135,ServerUi.BANK,5382,0,995);
        assertTrue(withdraw.allowed(ServerUi.BANK,false,ui));
        assertFalse(withdraw.allowed(ServerUi.SHOP,false,ui));
        assertFalse(PanelAction.item(145,ServerUi.BANK,5382,0,996).allowed(ServerUi.BANK,false,ui));
        assertArrayEquals(new byte[]{(byte)135,0,0,21,(byte)134,(byte)227,3},withdraw.encode(0));
        assertTrue(ui.update(27,new byte[0]));
        assertEquals(1,ui.snapshot().amountRevision);
        PanelAction amount=PanelAction.amount(ServerUi.BANK,250);
        assertFalse(amount.allowed(ServerUi.BANK,false,ui));
        assertTrue(amount.allowed(ServerUi.BANK,true,ui));
        assertArrayEquals(new byte[]{(byte)208,0,0,0,(byte)250},amount.encode(0));
    }

    @Test public void keepsTradePaddingOutOfTheOfferAndDecodesTutorialSmithing() {
        ServerUi ui=new ServerUi();
        Stream offer=new Stream(new byte[4+28*3]);
        offer.writeWord(3415);offer.writeWord(1);
        offer.writeWordBigEndian(2);offer.method433(996);
        for(int i=1;i<28;i++){offer.writeWordBigEndian(1);offer.method433(-1);}
        assertTrue(ui.update(53,offer.buffer));
        assertEquals(1,ui.snapshot().items(3415).length);
        assertEquals(995,ui.snapshot().items(3415)[0].id);
        Stream smith=new Stream(new byte[10]);
        smith.writeWord(1119);smith.writeWordBigEndian(4);smith.writeDWord(0);
        smith.writeWord(1206);smith.writeWordBigEndian(1);
        assertTrue(ui.update(34,smith.buffer));
        assertEquals(1205,ui.snapshot().items(1119)[0].id);
        assertTrue(PanelAction.item(145,994,1119,0,1205).allowed(994,false,ui));
        assertArrayEquals(new byte[]{120,3},PanelAction.tab(3).encode(0));
        assertTrue(ui.update(24,new byte[]{125}));
        assertEquals(3,ui.snapshot().flashTab);
        assertFalse(DialogueProtocol.blocksWorld(6179));
        assertTrue(DialogueProtocol.blocksWorld(2459));
        assertArrayEquals(new byte[]{(byte)185,58,25},PanelAction.button(7424,58025).encode(0));
    }

    @Test public void initialSkillSyncDoesNotProduceAnXpDrop() {
        ServerUi ui=new ServerUi();
        assertTrue(ui.update(134,new byte[]{0,0,82,0,0,1}));
        assertEquals(0,ui.snapshot().xpRevision);
        assertTrue(ui.update(134,new byte[]{0,0,83,0,0,2}));
        assertEquals(1,ui.snapshot().xpDrop);
        assertEquals(2,ui.snapshot().levelUp);
        assertEquals(99,ServerUi.level(13_034_431));
    }

    @Test public void privateMessagesUseOriginalPackedTextAndIgnoreSnapshots() {
        long recipient=ContactAction.encodeName("test user");
        assertEquals("test user",ContactAction.decodeName(recipient));
        byte[] bytes=new ContactAction(126,recipient,"hello world").encode(0);
        assertEquals(bytes.length-2,bytes[1]&255);
        Stream input=new Stream(bytes);
        input.currentOffset=2;
        assertEquals(recipient,input.readQWord());
        assertEquals("Hello world",TextInput.method525(bytes.length-10,input).trim());
        ServerUi ui=new ServerUi();
        assertTrue(ui.update(214,Arrays.copyOfRange(bytes,2,10)));
        assertTrue(ui.snapshot().ignored.contains(recipient));
        assertTrue(ui.update(214,new byte[0]));
        assertTrue(ui.snapshot().ignored.isEmpty());
    }

    @Test public void originalCacheCanRenderNpcPortraitAndSound() throws Exception {
        File cache=new File("../../2006Scape Server/data/cache");
        OriginalScene scene=new OriginalScene(cache);
        scene.render(3222,3218,0,14,0,0,new int[0],null,new int[0][],520,350,1,-1,-1);
        int[] portrait=scene.npcPortrait(1,80);
        assertNotNull(portrait);
        assertTrue(Arrays.stream(portrait).anyMatch(pixel->pixel!=0));
        try(RandomAccessFile data=new RandomAccessFile(new File(cache,"main_file_cache.dat"),"r");
            RandomAccessFile index=new RandomAccessFile(new File(cache,"main_file_cache.idx0"),"r")){
            byte[] sounds=new StreamLoader(new Decompressor(data,index,1).decompress(8)).getDataForName("sounds.dat");
            Sounds.unpack(new Stream(sounds));
            Stream effect=Sounds.method241(1,394);
            assertNotNull(effect);
            assertTrue(effect.currentOffset>44);
            assertEquals('R',effect.buffer[0]);
        }
    }
}
