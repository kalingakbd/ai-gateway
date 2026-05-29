package io.kbd.aigateway.domain.port;

import io.kbd.aigateway.domain.model.ImageJob;
import io.kbd.aigateway.domain.model.ImageJobStatus;
import io.kbd.aigateway.domain.model.Provider;

public interface ImageProviderPort {

    /**
     * Submit the job to the provider. Returns the provider-side job/request ID.
     * For synchronous providers, this blocks until complete and sets imageUrls before returning.
     */
    String submit(ImageJob job);

    /**
     * Poll the provider for the current status of a previously submitted job.
     * Updates imageUrls and errorMessage on the job.
     */
    ImageJob fetchResult(ImageJob job);

    /** Whether this provider supports async polling (false = submit() is blocking). */
    boolean supportsAsyncPolling();

    Provider provider();
}
