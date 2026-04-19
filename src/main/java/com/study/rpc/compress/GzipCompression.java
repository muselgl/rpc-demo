package com.study.rpc.compress;

import com.study.rpc.exception.RpcException;
import com.study.rpc.spi.Spi;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;


/**
 * @author liuguoliang
 */
public class GzipCompression implements Compression {

    // 使用jdk自带的zip去压缩
    @Override
    public byte[] compress(byte[] data) {
        if (data==null||data.length==0){
            return new byte[0];
        }
        try(ByteArrayOutputStream oos = new ByteArrayOutputStream();
            GZIPOutputStream gos = new GZIPOutputStream(oos)){
            gos.write(data);
            gos.finish();
            return oos.toByteArray();
        }catch (Exception e){
            throw new RpcException("压缩数据失败",e);
        }
    }

    @Override
    public byte[] decompress(byte[] compressData) {
        if (compressData == null || compressData.length == 0) {
            return new byte[0];
        }
        try(ByteArrayInputStream is = new ByteArrayInputStream(compressData);
            GZIPInputStream gis = new GZIPInputStream(is);
            ByteArrayOutputStream oos = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8*1024];
            int len = 0;
            while ((len = gis.read(buffer))!=-1){
                oos.write(buffer,0,len);
            }
            return oos.toByteArray();
        }catch (Exception e){
            throw new RpcException("解压缩数据失败",e);
        }
    }

    @Override
    public String getName() {
        return "gzip";
    }

    @Override
    public int code() {
        return 1;
    }
}
