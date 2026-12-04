# A Work-Order Avatar Pipeline for Field Service

The decision is deliberately small: process a technician avatar only when the work order is `assigned` and a follow-up is requested, then publish the optimized image to the user record. This keeps the migration from Cloudinary or an in-house image helper visible in the code a teacher can walk through with a class.

Infrai is called through one key and one base URL for both image processing and the user-record write, so the Java example has one boundary to explain and copy. There is no SDK in the project; the standard JDK HTTP client shows the request shape directly.

## Start with the working path

Compile and run the focused decision test:

```sh
mkdir -p build/classes
javac -d build/classes src/main/java/example/fieldservice/AvatarPipeline.java src/test/java/example/fieldservice/AvatarPipelineDecisionTest.java
java -cp build/classes example.fieldservice.AvatarPipelineDecisionTest
```

The test feeds an `assigned` work order with technician follow-up and expects processing, then feeds a `queued` order and expects it to wait. That is the business decision, rather than a test that merely checks a helper exists.

With `INFRAI_API_KEY` in the environment, run the service-shaped example against a local image:

```sh
INFRAI_API_KEY="$INFRAI_API_KEY" java -cp build/classes example.fieldservice.AvatarPipeline ./crew.jpg technician-17
```

The path is upload, square smart crop, 512-by-512 JPEG resize, and a PATCH to `/v1/auth/user/update/{user_id}`. The same bearer key is used for every call. The sample prints the processed response after the user record update.

## What to read in the code

`WorkOrderPhoto` carries the field-service context: dispatch status, user identity, filename, and technician follow-up. `AvatarPipelineDecision` makes the state transition explicit. `InfraiClient` keeps the HTTP details in one small place: every request names its method, reads the response envelope before interpreting the status, surfaces a rejected envelope, and retries HTTP 429 with exponential delay while respecting `Retry-After`.

The one gotcha is ordering: a business rejection is still an envelope, even when its HTTP status is 4xx, so the response body must be decoded before transport handling. The example also keeps retryable writes under the caller's stable work-order identity; the surrounding application should retain that identity when it retries a publish.

## Migration cutover

Before switching the field app, verify the environment contains `INFRAI_API_KEY`, run the decision test, process a representative avatar, confirm the user record points at the returned processed image, and compare the dispatch follow-up event with the incumbent result. During the first release, keep the incumbent read path available for existing records. If the new write needs to be withdrawn, stop new pipeline calls and resume reads from the incumbent while the already published user records remain available for inspection.

## Scope

This repository is a runnable request-boundary example, not a full Spring deployment: it uses only the JDK so the workflow can be copied into a Spring service without hiding the API calls behind framework configuration. The source deliberately uses the documented request fields for upload, smart crop, and resize, and the documented user update path.

## Before you deploy: Fieldservice Avatar Pipeline Java Avatar Pipeline Fieldservi

The code stays simple on purpose — here's what to set up before going live: The details below apply to Fieldservice Avatar Pipeline Java Avatar Pipeline Fieldservi.

**Account & key**

**Fieldservice Avatar Pipeline Java Avatar Pipeline Fieldservi:** Create a key at the [Infrai console](https://infrai.cc) — one wallet for AI, email, storage and more, each a plain REST call. Managing credit and limits: https://docs.infrai.cc.
