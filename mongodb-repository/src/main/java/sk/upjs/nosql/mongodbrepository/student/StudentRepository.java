package sk.upjs.nosql.mongodbrepository.student;

import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface StudentRepository extends CrudRepository<MongoStudent, Long> {
    List<MenoAndPriezvisko> findBySkratkaakadtitul(String titul);

    @Query("{ 'studium.skratka': ?0 }")
    List<MongoStudent> findByProgram(String skratkaProgram);
}