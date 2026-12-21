package designpatterns.architecture.optimisticlock.modern;

/**
 * O conflito é um resultado esperado do salvar, não uma exceção: o tipo selado obriga quem chama a
 * tratar os dois casos (veja o exemplo 40 Result). O Conflict traz o que está no banco e o que a pessoa
 * tentou gravar, que é tudo o que a tela precisa para mostrar a diferença.
 */
public sealed interface SaveResult {

    record Saved(Product product) implements SaveResult { }

    record Conflict(Product current, Product yours) implements SaveResult { }
}
