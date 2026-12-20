package app.plataforma.common;

import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Paginacao segura: limita o tamanho e aceita ordenacao apenas por campos de uma lista permitida. */
public final class PageRequests {
    public static final int MAX_SIZE = 100;

    private PageRequests() {}

    /**
     * @param sort    formato "campo,asc|desc" (campo da API)
     * @param allowed mapa campo-da-API -> propriedade da entidade
     */
    public static Pageable of(int page, int size, String sort, Map<String, String> allowed, String defaultProperty) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_SIZE);
        String property = defaultProperty;
        Sort.Direction direction = Sort.Direction.ASC;
        if (sort != null && !sort.isBlank()) {
            String[] parts = sort.split(",");
            String requested = allowed.get(parts[0].trim());
            if (requested == null) {
                throw ApiException.badRequest("ordenacao_invalida", "Campo de ordenacao nao permitido: " + parts[0]);
            }
            property = requested;
            if (parts.length > 1 && parts[1].trim().equalsIgnoreCase("desc")) {
                direction = Sort.Direction.DESC;
            }
        }
        return PageRequest.of(safePage, safeSize, Sort.by(direction, property).and(Sort.by(Sort.Direction.ASC, "id")));
    }
}
