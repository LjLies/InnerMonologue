import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import io.github.ljlies.innermonologue.ai.ActionPrompt;
class Check {
 static String decode(String encoded){return new String(Base64.getDecoder().decode(encoded),StandardCharsets.UTF_8);}
 public static void main(String[] args) throws Exception {
  var reader=new BufferedReader(new InputStreamReader(System.in));
  var p=ActionPrompt.INSTANCE;
  for(String line;(line=reader.readLine())!=null;){
   var f=line.split("\t",-1);
   var a=p.check(p.parse(decode(f[1]),0),decode(f[0]),Collections.emptyList());
   String label=a.isEmpty()?"N":a.size()>1?"A":a.get(0) instanceof ActionPrompt.Action.Todo?"T":"R";
   System.out.println(p.asksToRemind(decode(f[0]))+"\t"+label+"\t"+a.toString().replace("\n"," "));
  }
 }
}
