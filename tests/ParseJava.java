import javax.tools.*;
import com.sun.source.util.JavacTask;
import java.io.*;
import java.nio.file.*;
import java.util.*;
public class ParseJava {
    public static void main(String[] args) throws Exception {
        JavaCompiler c=ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> dc=new DiagnosticCollector<>();
        try(StandardJavaFileManager fm=c.getStandardFileManager(dc,null,null)) {
            List<File> fs=new ArrayList<>();
            try(var paths=Files.walk(Path.of(args[0]))) {paths.filter(p->p.toString().endsWith(".java")).forEach(p->fs.add(p.toFile()));}
            JavacTask task=(JavacTask)c.getTask(null,fm,dc,List.of("-proc:none"),null,fm.getJavaFileObjectsFromFiles(fs));
            int n=0;for(var unit:task.parse())n++;
            boolean errors=false;for(var d:dc.getDiagnostics())if(d.getKind()==Diagnostic.Kind.ERROR){System.err.println(d);errors=true;}
            if(errors)System.exit(1);System.out.println("PASS: parsed "+n+" Java source files (syntax only)");
        }
    }
}
