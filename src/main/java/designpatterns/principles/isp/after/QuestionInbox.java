package designpatterns.principles.isp.after;

import java.util.List;

/** Papel: perguntas de compradores. */
public interface QuestionInbox {

    List<String> pendingQuestions();

    void answerQuestion(String questionId, String text);
}
