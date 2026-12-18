package org.springframework.web.filter;

import com.google.common.hash.HashCode;
import com.google.common.hash.Hashing;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.io.InputStream;

public class Sha512ShallowEtagHeaderFilter extends ShallowEtagHeaderFilter {

	@Override
	protected String generateETagHeaderValue(InputStream inputStream, boolean isWeak) throws IOException {
		final byte[] bytes = StreamUtils.copyToByteArray(inputStream);
		final HashCode hash = Hashing.sha512().hashBytes(bytes);
		return (isWeak ? "W/" : "") + "\"" + hash + "\"";
	}
}
