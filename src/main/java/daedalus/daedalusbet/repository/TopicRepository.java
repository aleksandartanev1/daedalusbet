package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.RealLifeTopic;
import daedalus.daedalusbet.model.Sport;
import daedalus.daedalusbet.model.Topic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TopicRepository extends JpaRepository<Topic, Long> {

    @Query("select s from Sport s order by s.topicId")
    List<Sport> findAllSports();

    @Query("select t from RealLifeTopic t order by t.topicId")
    List<RealLifeTopic> findAllRealLifeTopics();

    boolean existsByNameIgnoreCase(String name);
}
