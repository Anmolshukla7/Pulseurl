package com.pulseurl;

import com.pulseurl.util.Base62Encoder;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class Base62EncoderTest {

    @Test
    void encodeAndDecodeRoundTrip() {
        for (long id = 1; id <= 500; id++) {
            String code = Base62Encoder.encode(id);
            assertThat(code).hasSizeGreaterThanOrEqualTo(4);
            assertThat(Base62Encoder.decode(code)).isEqualTo(id);
        }
    }

    @Test
    void nonPositiveIdThrowsException() {
        assertThatThrownBy(() -> Base62Encoder.encode(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Base62Encoder.encode(-5))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
