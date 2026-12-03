package com.exemple.kmerquiz.services;

import com.exemple.kmerquiz.dto.QuizDto;
import com.exemple.kmerquiz.dto.QuizRequest;
import com.exemple.kmerquiz.entity.Quiz;
import com.exemple.kmerquiz.entity.User;
import com.exemple.kmerquiz.entity.enums.Role;
import com.exemple.kmerquiz.entity.enums.StatusQuiz;
import com.exemple.kmerquiz.exceptions.BusinessRuleException;
import com.exemple.kmerquiz.exceptions.DuplicateResourceException;
import com.exemple.kmerquiz.exceptions.ResourceNotFoundException;
import com.exemple.kmerquiz.repository.QuizQuestionRepository;
import com.exemple.kmerquiz.repository.QuizRepository;
import com.exemple.kmerquiz.repository.UserRepository;
import com.exemple.kmerquiz.security.UserPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Partie 2 – Tests unitaires de QuizService (Mockito).
 * Adaptation au projet : pas de Party ni de QuizMapper ; le créateur du quiz
 * est l'utilisateur connecté (lu dans le SecurityContext par CurrentUser).
 */
@ExtendWith(MockitoExtension.class)
class QuizServiceTest {

    @Mock QuizRepository quizRepository;
    @Mock QuizQuestionRepository quizQuestionRepository;
    @Mock UserRepository userRepository;
    @Mock QuestionService questionService;
    @InjectMocks QuizService quizService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private QuizRequest request(LocalDate begin) {
        return new QuizRequest("Culture Cameroun", "Histoire et géographie", begin, null,
                100.0, 50.0, 10, LocalTime.of(0, 15), null);
    }

    /** Simule l'utilisateur connecté (équivalent du idUser du DTO dans le TP). */
    private User loginAs(Long idUser, Role role) {
        User user = new User();
        user.setIdUser(idUser);
        user.setPseudo("joueur237");
        user.setRole(role);
        UserPrincipal principal = new UserPrincipal(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
        return user;
    }

    private Quiz existingQuiz(Long id, User creator) {
        Quiz quiz = new Quiz();
        quiz.setIdQuiz(id);
        quiz.setTitle("Ancien titre");
        quiz.setBeginDate(LocalDate.of(2026, 1, 15));
        quiz.setStatus(StatusQuiz.IN_STANDBY);
        quiz.setCreatedBy(creator);
        return quiz;
    }

    // ---------- Tâche 2.1 ----------

    @Test
    @DisplayName("create : statut IN_STANDBY, date de début par défaut, créateur = utilisateur connecté")
    void create_shouldApplyDefaults() {
        // Arrange
        User user = loginAs(1L, Role.PLAYER);
        when(userRepository.getReferenceById(1L)).thenReturn(user);
        when(quizRepository.save(any(Quiz.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        quizService.create(request(null));

        // Assert
        ArgumentCaptor<Quiz> captor = ArgumentCaptor.forClass(Quiz.class);
        verify(quizRepository).save(captor.capture());
        Quiz saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(StatusQuiz.IN_STANDBY);
        assertThat(saved.isValidated()).isFalse();
        assertThat(saved.getBeginDate()).isNotNull();
        assertThat(saved.getCreatedBy()).isSameAs(user);
    }

    @Test
    @DisplayName("create : date de fin avant la date de début -> BusinessRuleException, rien n'est enregistré")
    void create_shouldThrow_whenEndDateBeforeBeginDate() {
        LocalDate begin = LocalDate.of(2026, 12, 10);
        QuizRequest invalid = new QuizRequest("Culture Cameroun", null, begin, begin.minusDays(1),
                100.0, 50.0, 10, null, null);

        assertThatThrownBy(() -> quizService.create(invalid))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("La date de fin doit être après la date de début");
        verify(quizRepository, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -50})
    @DisplayName("findTopQuiz : n <= 0 refusé sans interroger la base")
    void findTopQuiz_shouldReject_nonPositiveN(int n) {
        assertThatThrownBy(() -> quizService.findTopQuiz(n))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(quizRepository);
    }

    @Test
    @DisplayName("findTopQuiz : première page de n quiz triés par score total décroissant")
    void findTopQuiz_shouldAskForFirstPage_sortedByScoreDesc() {
        when(quizRepository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

        quizService.findTopQuiz(3);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(quizRepository).findAll(captor.capture());
        Pageable page = captor.getValue();
        assertThat(page.getPageNumber()).isZero();
        assertThat(page.getPageSize()).isEqualTo(3);
        assertThat(page.getSort().getOrderFor("totalScore").getDirection())
                .isEqualTo(Sort.Direction.DESC);
    }

    // ---------- Tâche 2.2 ----------

    @Test
    @DisplayName("create : score minimum supérieur au score total -> BusinessRuleException")
    void create_shouldThrow_whenScoreMinGreaterThanTotalScore() {
        QuizRequest invalid = new QuizRequest("Culture Cameroun", null, null, null,
                50.0, 80.0, 10, null, null);

        assertThatThrownBy(() -> quizService.create(invalid))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Le score minimum ne peut pas dépasser le score total");
        verify(quizRepository, never()).save(any());
    }

    @Test
    @DisplayName("update : la date de début est conservée si la requête n'en fournit pas")
    void update_shouldKeepBeginDate_whenRequestDateIsNull() {
        User owner = loginAs(1L, Role.PLAYER);
        Quiz quiz = existingQuiz(5L, owner);
        when(quizRepository.findById(5L)).thenReturn(Optional.of(quiz));

        quizService.update(5L, request(null));

        assertThat(quiz.getBeginDate()).isEqualTo(LocalDate.of(2026, 1, 15));
        assertThat(quiz.getTitle()).isEqualTo("Culture Cameroun");
    }

    @Test
    @DisplayName("delete : quiz absent -> ResourceNotFoundException, rien n'est supprimé")
    void delete_shouldThrow_whenQuizIsAbsent() {
        when(quizRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> quizService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Quiz non trouvé avec l'id 99");
        verify(quizRepository, never()).delete(any());
    }

    @Test
    @DisplayName("getById : le quiz est converti en DTO avec son créateur et son nombre de questions")
    void getById_shouldReturnMappedDto() {
        User owner = new User();
        owner.setIdUser(1L);
        owner.setPseudo("joueur237");
        Quiz quiz = existingQuiz(5L, owner);
        when(quizRepository.findById(5L)).thenReturn(Optional.of(quiz));
        when(quizQuestionRepository.countByQuizId(5L)).thenReturn(3L);

        QuizDto dto = quizService.getById(5L);

        assertThat(dto.idQuiz()).isEqualTo(5L);
        assertThat(dto.title()).isEqualTo("Ancien titre");
        assertThat(dto.idCreator()).isEqualTo(1L);
        assertThat(dto.creatorPseudo()).isEqualTo("joueur237");
        assertThat(dto.questionCount()).isEqualTo(3L);
    }

    // ---------- Tâche 8.3 – TDD : validation d'un quiz ----------

    private Quiz validatableQuiz() {
        Quiz quiz = existingQuiz(5L, null);
        quiz.setTotalScore(100.0);
        quiz.setScoreMin(50.0);
        return quiz;
    }

    @Test
    @DisplayName("validate règle 1 : quiz inexistant -> ResourceNotFoundException (404)")
    void validate_shouldThrowNotFound_whenQuizIsAbsent() {
        when(quizRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> quizService.validate(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("validate règle 2 : quiz déjà validé -> DuplicateResourceException (409)")
    void validate_shouldThrowConflict_whenAlreadyValidated() {
        Quiz quiz = validatableQuiz();
        quiz.setValidated(true);
        when(quizRepository.findById(5L)).thenReturn(Optional.of(quiz));

        assertThatThrownBy(() -> quizService.validate(5L))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Le quiz 5 est déjà validé");
    }

    @Test
    @DisplayName("validate règle 3 : quiz terminé (FINISH) -> BusinessRuleException (400)")
    void validate_shouldRefuse_whenQuizIsFinished() {
        Quiz quiz = validatableQuiz();
        quiz.setStatus(StatusQuiz.FINISH);
        when(quizRepository.findById(5L)).thenReturn(Optional.of(quiz));

        assertThatThrownBy(() -> quizService.validate(5L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Un quiz terminé ne peut plus être validé");
        assertThat(quiz.isValidated()).isFalse();
    }

    @Test
    @DisplayName("validate règle 4 : score minimum > score total -> BusinessRuleException (400)")
    void validate_shouldRefuse_whenScoreMinGreaterThanTotalScore() {
        Quiz quiz = validatableQuiz();
        quiz.setScoreMin(150.0);
        when(quizRepository.findById(5L)).thenReturn(Optional.of(quiz));

        assertThatThrownBy(() -> quizService.validate(5L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Le score minimum ne peut pas dépasser le score total");
        assertThat(quiz.isValidated()).isFalse();
    }

    @Test
    @DisplayName("validate règle 5 : succès -> validated = true et DTO renvoyé")
    void validate_shouldMarkQuizAsValidated() {
        Quiz quiz = validatableQuiz();
        when(quizRepository.findById(5L)).thenReturn(Optional.of(quiz));

        QuizDto dto = quizService.validate(5L);

        assertThat(quiz.isValidated()).isTrue();
        assertThat(dto.validated()).isTrue();
        assertThat(dto.idQuiz()).isEqualTo(5L);
    }
}
