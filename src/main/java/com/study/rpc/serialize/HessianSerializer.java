package com.study.rpc.serialize;

import com.caucho.hessian.io.Hessian2Input;
import com.caucho.hessian.io.Hessian2Output;
import lombok.extern.slf4j.Slf4j;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

/**
 * @author liuguoliang
 */
@Slf4j
public class HessianSerializer implements Serializer {
    @Override
    public byte[] serialize(Object o) {
        try(ByteArrayOutputStream oos = new ByteArrayOutputStream();){
            Hessian2Output hessian2Output = new Hessian2Output(oos);
            hessian2Output.writeObject(o);
            hessian2Output.flush();
            return oos.toByteArray();
        }catch (Exception e){
            log.error("Hessian 序列化失败 {}",o.getClass().getName(),e);
            return new byte[0];
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T deserialize(byte[] data, Class<T> clazz) {
        try(ByteArrayInputStream is = new ByteArrayInputStream(data);) {
            Hessian2Input hessian2Input = new Hessian2Input(is);
            return (T) hessian2Input.readObject();
        }catch (Exception e){
            log.error("Hessian 反序列化失败 {}",clazz.getName(),e);
            return null;
        }
    }

    @Override
    public String getName() {
        return "hessian";
    }

    @Override
    public int code() {
        return 1;
    }
}
