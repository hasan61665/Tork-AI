import com.gametork.torkai.AttentionModel;
import java.nio.file.*;
import java.io.*;
public class AttentionTrain {
 public static void main(String[] args)throws Exception{
  String corpus=Files.readString(Path.of(args[0]));AttentionModel m=new AttentionModel(2026);
  int cut=corpus.length()*4/5;String train=corpus.substring(0,cut),test=corpus.substring(cut);
  double before=m.loss(test);double loss=m.train(train,1100,2027,.005f);double after=m.loss(test);
  if(!Double.isFinite(loss)||!Double.isFinite(after))throw new AssertionError("Nonfinite model");
  try(OutputStream out=Files.newOutputStream(Path.of(args[1]))){m.save(out);}
  try(InputStream in=Files.newInputStream(Path.of(args[1]))){AttentionModel loaded=AttentionModel.load(in);if(Math.abs(loaded.loss(test)-after)>1e-6)throw new AssertionError("Roundtrip mismatch");}
  System.out.printf("Attention parameters=%d validation %.3f -> %.3f%n",AttentionModel.parameters(),before,after);
 }
}
