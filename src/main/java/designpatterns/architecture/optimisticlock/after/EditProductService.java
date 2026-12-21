package designpatterns.architecture.optimisticlock.after;

import designpatterns.architecture.optimisticlock.Database;
import designpatterns.architecture.optimisticlock.Row;

import java.util.ArrayList;
import java.util.List;

/**
 * O salvar da tela de edição com uma política explícita para o conflito. O lock otimista só detecta;
 * o que fazer com o conflito é decisão de produto, e cada uma das três tem um custo.
 */
public final class EditProductService {

    public enum OnConflict {
        /** Mostra o erro, a pessoa recarrega e refaz a edição. O padrão seguro. */
        REJECT,
        /** Tenta juntar as duas edições campo a campo; só pergunta se os dois mexeram no mesmo campo. */
        MERGE,
        /** Last-writer-wins como escolha consciente: a pessoa viu o conflito e mandou sobrescrever. */
        OVERWRITE
    }

    /** Os dois lados mexeram no mesmo campo: o merge não decide por ninguém. */
    public static final class MergeConflictException extends RuntimeException {
        @java.io.Serial
        private static final long serialVersionUID = 1L;
        private final transient List<String> fields;
        private final transient Row current;

        public MergeConflictException(List<String> fields, Row current) {
            super("os dois editaram: " + String.join(", ", fields));
            this.fields = fields;
            this.current = current;
        }

        public List<String> fields() {
            return fields;
        }

        public Row current() {
            return current;
        }
    }

    private final VersionedProductMapper mapper;
    private final List<String> audit = new ArrayList<>();

    public EditProductService(Database db) {
        this.mapper = new VersionedProductMapper(db);
    }

    public Row open(String sku) {
        return mapper.find(sku);
    }

    /**
     * @param base o que a tela carregou (precisa ir junto para o merge de três vias)
     * @param mine o que a pessoa quer gravar, com a versão que a tela carregou
     */
    public Row save(String user, Row base, Row mine, OnConflict onConflict) {
        try {
            return mapper.save(mine);
        } catch (OptimisticLockException e) {
            if (onConflict == OnConflict.REJECT) {
                throw e;
            }
            Row theirs = mapper.find(mine.sku());
            if (onConflict == OnConflict.MERGE) {
                ThreeWayMerge.Outcome o = ThreeWayMerge.merge(base, mine, theirs);
                if (!o.conflicts().isEmpty()) {
                    throw new MergeConflictException(o.conflicts(), theirs);
                }
                return mapper.save(o.merged());
            }
            audit.add(user + " sobrescreveu v" + theirs.version() + " sabendo do conflito");
            return mapper.save(mine.withVersion(theirs.version()));
        }
    }

    public List<String> audit() {
        return List.copyOf(audit);
    }
}
