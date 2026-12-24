import java.io.*;import java.nio.file.*;import com.google.gson.*;import com.mojang.serialization.JsonOps;
public class Assets{public static void main(String[] a)throws Exception{Path r=Path.of(a[0]);
 net.minecraft.SharedConstants.tryDetectVersion();net.minecraft.server.Bootstrap.bootStrap();net.minecraft.client.core.registries.BuiltInClientRegistries.bootStrap();
 for(File f:r.resolve("models/item").toFile().listFiles())try(Reader x=new FileReader(f)){var m=net.minecraft.client.resources.model.cuboid.CuboidModel.fromStream(x);System.out.println("model ok "+f.getName()+" geometry="+(m.geometry()!=null)+" display="+(m.transforms()!=null));}
 for(File f:r.resolve("items").toFile().listFiles())try(Reader x=new FileReader(f)){net.minecraft.client.renderer.item.ClientItem.CODEC.parse(JsonOps.INSTANCE,JsonParser.parseReader(x)).getOrThrow();System.out.println("client item ok "+f.getName());}
 for(File f:r.resolve("textures/item").toFile().listFiles())if(f.getName().endsWith("mcmeta"))try(Reader x=new FileReader(f)){net.minecraft.client.resources.metadata.animation.AnimationMetadataSection.CODEC.parse(JsonOps.INSTANCE,JsonParser.parseReader(x).getAsJsonObject().get("animation")).getOrThrow();System.out.println("animation ok "+f.getName());}
 System.exit(0);
}}
