package checkers.io;

import checkers.game.Game;
import checkers.model.Board;
import checkers.model.Color;
import checkers.model.Move;
import checkers.model.Position;
import checkers.rules.RuleSet;
import checkers.rules.RuleSets;
import checkers.util.SeededRandom;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;

/**
 * Сохранение и загрузка партии в JSON через Jackson. Партия хранится как
 * «начальная позиция + зерно + журнал ходов»; при загрузке ходы проигрываются заново,
 * поэтому восстанавливается всё: счётчики ничьей, повторения позиций, возможность отмены хода.
 * Генератор случайных чисел восстанавливается по зерну и числу шагов.
 */
public final class GameStorage {
    private static final ObjectMapper MAPPER = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private GameStorage() {
    }

    /**
     * Снимок партии в виде DTO.
     *
     * @param game партия
     * @return данные для сериализации
     */
    public static GameDto toDto(Game game) {
        GameDto dto = new GameDto();
        dto.rules = game.rules().name();
        dto.seed = game.random().seed();
        dto.rngSteps = game.random().steps();
        dto.startSide = game.startPosition().side().name();
        dto.startBoard = game.startPosition().rows();
        dto.moves = game.journal().stream().map(Move::notation).collect(Collectors.toList());
        dto.board = game.position().rows();
        dto.sideToMove = game.sideToMove().name();
        dto.result = game.result().name();
        dto.endReason = game.endReason().name();
        return dto;
    }

    /**
     * Восстанавливает партию из DTO и проверяет целостность.
     *
     * @param dto данные
     * @return партия в сохранённом состоянии
     * @throws IOException если данные неполны, ход недопустим или итоговое состояние не совпало с записанным
     */
    public static Game fromDto(GameDto dto) throws IOException {
        if (dto.rules == null || dto.startSide == null || dto.startBoard == null || dto.moves == null) {
            throw new IOException("В сохранении нет обязательных полей");
        }
        try {
            RuleSet rules = RuleSets.byName(dto.rules);
            Position start = new Position(Board.fromRows(dto.startBoard), Color.valueOf(dto.startSide));
            Game game = new Game(rules, start, new SeededRandom(dto.seed, dto.rngSteps));
            dto.moves.forEach(game::play);
            verify(dto, game);
            return game;
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw new IOException("Сохранение повреждено: " + e.getMessage(), e);
        }
    }

    private static void verify(GameDto dto, Game game) throws IOException {
        if (dto.board != null && !dto.board.equals(game.position().rows())) {
            throw new IOException("Сохранение повреждено: расстановка не совпадает с ходами");
        }
        if (dto.sideToMove != null && !dto.sideToMove.equals(game.sideToMove().name())) {
            throw new IOException("Сохранение повреждено: очередь хода не совпадает с ходами");
        }
        if (dto.result != null && !dto.result.equals(game.result().name())) {
            throw new IOException("Сохранение повреждено: итог не совпадает с ходами");
        }
    }

    /**
     * JSON-текст.
     *
     * @param game партия
     * @return JSON-текст
     * @throws IOException если сериализация не удалась
     */
    public static String toJson(Game game) throws IOException {
        return MAPPER.writeValueAsString(toDto(game));
    }

    /**
     * Восстановленная партия.
     *
     * @param json JSON-текст
     * @return восстановленная партия
     * @throws IOException если JSON некорректен или сохранение повреждено
     */
    public static Game fromJson(String json) throws IOException {
        return fromDto(MAPPER.readValue(json, GameDto.class));
    }

    /**
     * Сохраняет партию в файл (каталоги по пути создаются).
     *
     * @param game партия
     * @param file файл
     * @throws IOException если записать не удалось
     */
    public static void save(Game game, Path file) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        MAPPER.writeValue(file.toFile(), toDto(game));
    }

    /**
     * Загружает партию из файла.
     *
     * @param file файл
     * @return восстановленная партия
     * @throws IOException если файл не читается или повреждён
     */
    public static Game load(Path file) throws IOException {
        return fromDto(MAPPER.readValue(file.toFile(), GameDto.class));
    }
}
