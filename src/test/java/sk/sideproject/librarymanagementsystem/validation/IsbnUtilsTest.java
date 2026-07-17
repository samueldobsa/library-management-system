package sk.sideproject.librarymanagementsystem.validation;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IsbnUtilsTest {

    @Test
    void validatesAndNormalizesIsbn13() {
        assertThat(IsbnUtils.isValid("978-0-13-468599-1")).isTrue();
        assertThat(IsbnUtils.normalize(" 978-0-13-468599-1 ")).isEqualTo("9780134685991");
    }

    @Test
    void validatesIsbn10IncludingXChecksum() {
        assertThat(IsbnUtils.isValid("0-8044-2957-X")).isTrue();
    }

    @Test
    void rejectsInvalidChecksumAndCharacters() {
        assertThat(IsbnUtils.isValid("9780134685992")).isFalse();
        assertThat(IsbnUtils.isValid("97801346A5991")).isFalse();
    }
}
