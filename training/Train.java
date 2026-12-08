import com.gametork.torkai.TinyModel;
import java.nio.file.*;
import java.io.*;
public class Train {
 public static void main(String[] args)throws Exception{
  String corpus=Files.readString(Path.of(args[0])); TinyModel model=new TinyModel(42);
  double before=model.loss(corpus); double train=model.train(corpus,30000,43,0.025f); double after=model.loss(corpus);
  if(!Double.isFinite(after)||after>=before)throw new AssertionError("Training failed");
  try(OutputStream out=Files.newOutputStream(Path.of(args[1]))){model.save(out);}
  TinyModel restored;try(InputStream in=Files.newInputStream(Path.of(args[1]))){restored=TinyModel.load(in);}
  if(Math.abs(restored.loss(corpus)-after)>1e-6)throw new AssertionError("Serialization mismatch");
  System.out.printf("Parameters: %d; training corpus loss %.3f -> %.3f; SGD mean %.3f%n",TinyModel.parameters(),before,after,train);
  System.out.println("Experimental continuation: "+restored.generate("merhaba,",100,99));
 }
}
