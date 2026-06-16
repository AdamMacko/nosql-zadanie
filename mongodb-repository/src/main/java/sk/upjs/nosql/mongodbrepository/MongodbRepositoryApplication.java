package sk.upjs.nosql.mongodbrepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import sk.upjs.nosql.mongodbrepository.student.StudentService;

@SpringBootApplication
public class MongodbRepositoryApplication {

    public static void main(String[] args) {
        SpringApplication.run(MongodbRepositoryApplication.class, args);
    }

    @Bean
    public CommandLineRunner run(StudentService studentService) {
        return args -> {
            System.out.println("=== Mazanie starych dat ===");
            studentService.deleteAllStudents();

            System.out.println("=== Vkladanie studentov ===");
            studentService.insertAllStudents();

            System.out.println("=== Vsetky studijne programy ===");
            studentService.printVsetkyProgramy();

            System.out.println("=== Vypis vsetkych studentov ===");
            studentService.printAllStudents();

            System.out.println("=== Studenti s titulom Mgr. ===");
            studentService.getByTitul("Mgr.").forEach(s ->
                    System.out.println(s.getMeno() + " " + s.getPriezvisko())
            );
            System.out.println("=== Studenti v roku 1998 na programe MCH ===");
            studentService.printByRokAProgram(1998, "MCH");

            System.out.println("=== Test indexu ===");
            studentService.testIndex();

            System.out.println("=== Pocty studentov podla roku a programu ===");
            studentService.printPoctyStudentov();
        };
    }
}