import org.libtorrent4j.*;
import org.libtorrent4j.swig.*;
import org.libtorrent4j.alerts.*;
import java.nio.file.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
/** Real peer exchange on loopback, using our own random bytes; no public torrent network. */
public final class TorrentPeerTest {
    static void ok(boolean v,String msg){if(!v)throw new AssertionError(msg);System.out.println("PASS "+msg);}
    static SessionManager session(int port){
        SettingsPack p=new SettingsPack().listenInterfaces("127.0.0.1:"+port).connectionsLimit(20);
        p.setEnableDht(false);p.setEnableLsd(false);
        p.setBoolean(settings_pack.bool_types.enable_upnp.swigValue(),false);p.setBoolean(settings_pack.bool_types.enable_natpmp.swigValue(),false);
        SessionManager s=new SessionManager(false);s.start(new SessionParams(p));return s;
    }
    static TorrentHandle add(SessionManager s,AddTorrentParams p,File dir,boolean metadata){
        p.setSavePath(dir.getAbsolutePath());
        torrent_flags_t flags=p.getFlags().and_(TorrentFlags.PAUSED.inv()).and_(TorrentFlags.AUTO_MANAGED.inv()).or_(TorrentFlags.DUPLICATE_IS_ERROR);
        if(metadata)flags=flags.or_(TorrentFlags.DEFAULT_DONT_DOWNLOAD);
        p.setFlags(flags);error_code ec=new error_code();TorrentHandle h=new TorrentHandle(s.swig().add_torrent(p.swig(),ec));
        if(ec.value()!=0||!h.isValid())throw new AssertionError(ec.message());h.resume();return h;
    }
    public static void main(String[] args)throws Exception{
        Path root=Files.createTempDirectory("spectra-torrent-test"),seedDir=Files.createDirectory(root.resolve("seed")),dest=Files.createDirectory(root.resolve("dest")),folder=Files.createDirectory(seedDir.resolve("payload"));
        byte[] bytes=new byte[512*1024],more=new byte[384*1024];new Random(42).nextBytes(bytes);new Random(43).nextBytes(more);
        Files.write(folder.resolve("file.bin"),bytes);Files.write(Files.createDirectory(folder.resolve("nested")).resolve("second.bin"),more);
        TorrentInfo ti=new TorrentInfo(new TorrentBuilder().path(folder.toFile()).flags(TorrentBuilder.V1_ONLY).pieceSize(16384).generate().entry().bencode());
        ok(ti.isValid()&&ti.numFiles()==2,"generated and parsed multi-file .torrent");
        SessionManager seed=session(49483),leecher=session(49484);
        try{
            AddTorrentParams a=new AddTorrentParams();a.setTorrentInfo(ti);a.setFlags(a.getFlags().or_(TorrentFlags.SEED_MODE));
            TorrentHandle sh=add(seed,a,seedDir.toFile(),false);
            long expiry=System.currentTimeMillis()+15000;while(!sh.status(true).isSeeding()&&System.currentTimeMillis()<expiry){TorrentStatus ts=sh.status(true);System.out.println("seed "+ts.state()+" "+ts.totalDone()+"/"+ts.total()+" error="+ts.errorCode().getMessage()+" flags="+ts.flags().to_int());Thread.sleep(1000);}
            ok(sh.status(true).isSeeding(),"seed-mode handle for generated original bytes");
            System.out.println("Seed listen port "+seed.swig().listen_port()+"; leecher "+leecher.swig().listen_port());
            String magnet=sh.makeMagnetUri();AddTorrentParams mp=AddTorrentParams.parseMagnetUri(magnet);
            ok(mp.getInfoHashes().getBest().toHex().equals(ti.infoHashes().getBest().toHex()),"magnet hash matches torrent metadata");
            TorrentHandle lh=add(leecher,mp,dest.toFile(),true);
            expiry=System.currentTimeMillis()+30000;
            while(!lh.status(true).hasMetadata()&&System.currentTimeMillis()<expiry){lh.swig().connect_peer(new TcpEndpoint("127.0.0.1",seed.swig().listen_port()).swig());Thread.sleep(500);System.out.println("metadata state "+lh.status(true).state()+" peers "+lh.status(true).numPeers()+" candidates "+lh.status(true).connectCandidates()+" seed peers "+sh.status(true).numPeers());}
            ok(lh.status(true).hasMetadata(),"magnet metadata fetched from a real peer");
            TorrentInfo fetched=lh.torrentFile();ok(fetched.numFiles()==2,"metadata includes both files");
            lh.unsetFlags(TorrentFlags.DEFAULT_DONT_DOWNLOAD);lh.prioritizeFiles(Priority.array(Priority.DEFAULT,fetched.numFiles()));
            lh.pause();ok(lh.isValid(),"pause retains torrent handle");lh.resume();
            expiry=System.currentTimeMillis()+30000;
            while(!lh.status(true).isFinished()&&System.currentTimeMillis()<expiry){lh.swig().connect_peer(new TcpEndpoint("127.0.0.1",seed.swig().listen_port()).swig());Thread.sleep(300);}
            ok(lh.status(true).isFinished(),"real multi-file download reached completion");
            CountDownLatch done=new CountDownLatch(1);
            final byte[][] resume=new byte[1][];
            leecher.addListener(new AlertListener(){public int[] types(){return new int[]{AlertType.SAVE_RESUME_DATA.swig()};}public void alert(Alert<?> alert){resume[0]=AddTorrentParams.writeResumeDataBuf(((SaveResumeDataAlert)alert).params());done.countDown();}});
            lh.pause();lh.saveResumeData(TorrentHandle.SAVE_INFO_DICT.or_(TorrentHandle.FLUSH_DISK_CACHE));
            ok(done.await(15,TimeUnit.SECONDS)&&resume[0].length>0,"flushed and serialized resume data");
            ok(Arrays.equals(bytes,Files.readAllBytes(dest.resolve("payload/file.bin")))&&Arrays.equals(more,Files.readAllBytes(dest.resolve("payload/nested/second.bin"))),"downloaded files exactly match seed bytes");
            error_code ec=new error_code();AddTorrentParams restored=new AddTorrentParams(libtorrent.read_resume_data_ex(Vectors.bytes2byte_vector(resume[0]),ec));
            ok(ec.value()==0&&restored.getInfoHashes().getBest().toHex().equals(ti.infoHashes().getBest().toHex()),"resume data round trip");
        }finally{leecher.stop();seed.stop();}
    }
}
