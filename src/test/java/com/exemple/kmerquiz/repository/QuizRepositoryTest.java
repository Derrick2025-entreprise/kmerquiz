package com.exemple.kmerquiz.repository;

import com.exemple.kmerquiz.entity.Category;
import com.exemple.kmerquiz.entity.Question;
import com.exemple.kmerquiz.entity.Quiz;
import com.exemple.kmerquiz.entity.QuizQuestion;
import com.exemple.kmerquiz.entity.QuizQuestionId;
import com.exemple.kmerquiz.entity.User;
import com.exemple.kmerquiz.entity.UserStatus;
import com.exemple.kmerquiz.entity.enums.Role;
import com.exemple.kmerquiz.entity.enums.StatusQuiz;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tâche 5.3 – QuizRepositoryTest.
 * Adaptation : pas de Party ni de Gain. On enregistre un User et trois Quiz, puis on teste
 * la requête @Query search(status, title, creatorId), le tri utilisé par findTopQuiz, et
 * (bonus) le graphe Quiz -> QuizQuestion -> Question -> Category.
 */
@DataJpaTest
@ActiveProfiles("test")
class QuizRepositoryTest {

    @Autowired QuizRepository quizRepository;
    @Autowired UserRepository userRepository;
    @Autowired QuestionRepository questionRepository;
    @Autowired CategoryRepository categoryRepository;
    @Autowired QuizQuestionRepository quizQuestionRepository;

    private User alice;
    private User bob;
    private Quiz capitales;

    private User user(String pseudo, String email) {
        User u = new User();
        u.setPseudo(pseudo);
        u.setEmail(email);
        u.setPassword("hash");
        u.setRole(Role.PLAYER);
        u.setStatus(UserStatus.ACTIVE);
        u.setInscriptionDate(LocalDate.now());
        return userRepository.save(u);
    }

    private Quiz quiz(String title, StatusQuiz status, double totalScore, LocalDate end, User creator) {
        Quiz q = new Quiz();
        q.setTitle(title);
        q.setStatus(status);
        q.setTotalScore(totalScore);
        q.setEndDate(end);
        q.setCreatedBy(creator);
        return quizRepository.save(q);
    }

    @BeforeEach
    void setUp() {
        alice = user("ngonoAlice", "alice@estlc.cm");
        bob = user("essombaBob", "bob@gmail.com");
        capitales = quiz("Capitales africaines", StatusQuiz.IN_STANDBY, 100, LocalDate.of(2026, 12, 31), alice);
        quiz("Histoire du Cameroun", StatusQuiz.IN_PROGRESS, 200, LocalDate.of(2027, 1, 15), alice);
        quiz("Football africain", StatusQuiz.IN_STANDBY, 50, LocalDate.of(2027, 2, 1), bob);
    }

    @Test
    @DisplayName("search sans filtre renvoie tous les quiz, triés par identifiant")
    void search_withoutFilter_shouldReturnAll() {
        assertThat(quizRepository.search(null, null, null))
                .extracting(Quiz::getTitle)
                .containsExactly("Capitales africaines", "Histoire du Cameroun", "Football africain");
    }

    @Test
    @DisplayName("search filtre par statut")
    void search_shouldFilterByStatus() {
        assertThat(quizRepository.search(StatusQuiz.IN_STANDBY, null, null))
                .extracting(Quiz::getTitle)
                .containsExactly("Capitales africaines", "Football africain");
    }

    @Test
    @DisplayName("search filtre par morceau de titre, sans tenir compte de la casse")
    void search_shouldFilterByTitleIgnoringCase() {
        assertThat(quizRepository.search(null, "AFRIC", null))
                .extracting(Quiz::getTitle)
                .containsExactly("Capitales africaines", "Football africain");
    }

    @Test
    @DisplayName("search filtre par créateur et combine les filtres")
    void search_shouldFilterByCreator_andCombineFilters() {
        assertThat(quizRepository.search(null, null, alice.getIdUser())).hasSize(2);
        assertThat(quizRepository.search(StatusQuiz.IN_STANDBY, "afric", alice.getIdUser()))
                .extracting(Quiz::getTitle)
                .containsExactly("Capitales africaines");
    }

    @Test
    @DisplayName("Tri utilisé par findTopQuiz : score total décroissant")
    void findAll_sortedByTotalScoreDesc() {
        assertThat(quizRepository.findAll(PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "totalScore"))))
                .extracting(Quiz::getTitle)
                .containsExactly("Histoire du Cameroun", "Capitales africaines");
    }

    @Test
    @DisplayName("Bonus : graphe Quiz -> QuizQuestion -> Question -> Category")
    void quizQuestionGraph_shouldBeQueryable() {
        Category geo = new Category();
        geo.setName("Géographie");
        geo = categoryRepository.save(geo);

        Question question = new Question();
        question.setLabel1("Quelle est la capitale du Cameroun ?");
        question.setCategories(Set.of(geo));
        question = questionRepository.save(question);

        QuizQuestionId id = new QuizQuestionId();
        id.setIdQuiz(capitales.getIdQuiz());
        id.setIdQuestion(question.getIdQuestion());
        QuizQuestion link = new QuizQuestion();
        link.setId(id);
        link.setQuiz(capitales);
        link.setQuestion(question);
        link.setStatus(true);
        quizQuestionRepository.save(link);

        assertThat(quizQuestionRepository.countByQuizId(capitales.getIdQuiz())).isEqualTo(1);
        assertThat(quizQuestionRepository.findByQuizId(capitales.getIdQuiz()))
                .extracting(qq -> qq.getQuestion().getLabel1())
                .containsExactly("Quelle est la capitale du Cameroun ?");
        assertThat(questionRepository.search(geo.getIdCategory(), null))
                .extracting(Question::getIdQuestion)
                .containsExactly(question.getIdQuestion());
    }
}
