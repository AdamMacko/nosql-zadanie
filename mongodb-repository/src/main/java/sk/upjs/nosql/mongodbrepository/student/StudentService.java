package sk.upjs.nosql.mongodbrepository.student;

import nosql.aislike.DaoFactory;
import nosql.aislike.StudentDao;
import nosql.aislike.entity.Student;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.bson.Document;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class StudentService {
    private final StudentDao studentDao = DaoFactory.INSTANCE.getStudentDao();
    private final StudentRepository repository;
    private final MongoTemplate mongoTemplate;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("d.M.yyyy");

    public StudentService(StudentRepository repository, MongoTemplate mongoTemplate) {
        this.repository = repository;
        this.mongoTemplate = mongoTemplate;
    }

    public void insertAllStudents() {
        List<Student> students = studentDao.getAll();
        List<MongoStudent> mongoStudents = students.stream().map(MongoStudent::new).toList();
        repository.saveAll(mongoStudents);
    }

    public void printAllStudents() {
        repository.findAll().forEach(System.out::println);
    }

    public void deleteAllStudents() {
        repository.deleteAll();
    }

    public List<MenoAndPriezvisko> getByTitul(String titul) {
        return repository.findBySkratkaakadtitul(titul);
    }

    public void printByRokAProgram(int rok, String skratkaProgram) {
        LocalDate rokStart = LocalDate.of(rok, 9, 1);
        LocalDate rokEnd = LocalDate.of(rok + 1, 8, 31);

        repository.findByProgram(skratkaProgram).stream()
                .filter(s -> s.getStudium().stream().anyMatch(st -> {
                    if (!skratkaProgram.equals(st.getSkratka())) return false;
                    LocalDate zaciatok = parseDate(st.getZaciatokStudia());
                    LocalDate koniec = parseDateOrMax(st.getKoniecStudia());
                    if (zaciatok == null) return false;
                    return !zaciatok.isAfter(rokEnd) && !koniec.isBefore(rokStart);
                }))
                .forEach(s -> System.out.println(s.getMeno() + " " + s.getPriezvisko()));
    }

    private LocalDate parseDate(String text) {
        if (text == null || text.isBlank()) return null;
        try {
            return LocalDate.parse(text, FORMATTER);
        } catch (Exception e) {
            return null;
        }
    }

    private LocalDate parseDateOrMax(String text) {
        LocalDate parsed = parseDate(text);
        return parsed == null ? LocalDate.of(9999, 12, 31) : parsed;
    }

    public void printVsetkyProgramy() {
        List<MongoStudent> all = new ArrayList<>();
        repository.findAll().forEach(all::add);
        all.stream()
                .flatMap(s -> s.getStudium().stream())
                .map(s -> s.getSkratka() + " - " + s.getPopis())
                .distinct()
                .sorted()
                .forEach(System.out::println);
    }

    public void testIndex() {
        Query query = new Query(Criteria.where("studium.skratka").is("I"));

        long start = System.currentTimeMillis();
        mongoTemplate.find(query, MongoStudent.class);
        long end = System.currentTimeMillis();
        System.out.println("Cas bez indexu: " + (end - start) + " ms");

        mongoTemplate.indexOps(MongoStudent.class)
                .ensureIndex(new Index("studium.skratka", Sort.Direction.ASC));

        start = System.currentTimeMillis();
        mongoTemplate.find(query, MongoStudent.class);
        end = System.currentTimeMillis();
        System.out.println("Cas s indexom: " + (end - start) + " ms");
    }

    public void printPoctyStudentov() {
        List<MongoStudent> all = new ArrayList<>();
        repository.findAll().forEach(all::add);

        // mapa: "rok|program" -> pocet
        java.util.Map<String, Integer> pocty = new java.util.TreeMap<>();

        for (MongoStudent student : all) {
            for (MongoStudium st : student.getStudium()) {
                LocalDate zaciatok = parseDate(st.getZaciatokStudia());
                if (zaciatok == null) continue;
                LocalDate koniec = parseDateOrMax(st.getKoniecStudia());

                int rokZaciatku = academicYearOf(zaciatok);
                int rokKonca = koniec.getYear() >= 9999 ? rokZaciatku : academicYearOf(koniec);

                for (int rok = rokZaciatku; rok <= rokKonca; rok++) {
                    String key = rok + "|" + st.getSkratka();
                    pocty.merge(key, 1, Integer::sum);
                }
            }
        }

        System.out.printf("%-10s %-15s %s%n", "Rok", "Program", "Pocet");
        System.out.println("-".repeat(35));
        pocty.forEach((key, pocet) -> {
            String[] parts = key.split("\\|");
            System.out.printf("%-10s %-15s %s%n", parts[0], parts[1], pocet);
        });
    }

    private int academicYearOf(LocalDate date) {
        return date.getMonthValue() >= 9 ? date.getYear() : date.getYear() - 1;
    }
}