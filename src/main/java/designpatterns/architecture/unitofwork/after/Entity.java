package designpatterns.architecture.unitofwork.after;

import java.util.Map;

/** O que a unidade de trabalho precisa saber de um objeto para gravá-lo: tabela, id e as colunas. */
public interface Entity {

    String table();

    String id();

    Map<String, Object> state();
}
