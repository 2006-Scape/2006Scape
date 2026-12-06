package org.scapegod.mobile;
final class ArchiveStream {
 final byte[] data; int currentOffset;
 ArchiveStream(byte[] data){this.data=data;}
 int readUnsignedByte(){return data[currentOffset++]&255;}
 int readUnsignedWord(){return (readUnsignedByte()<<8)|readUnsignedByte();}
 int read3Bytes(){return (readUnsignedByte()<<16)|readUnsignedWord();}
 int readDWord(){return (readUnsignedWord()<<16)|readUnsignedWord();}
}
