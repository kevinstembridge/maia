# amy UI

The Angular app for amy. It is built by Gradle (`:apps:amy:ui:buildAngularApp`) into the Spring Boot app's static
resources, and served by it.

`maia-libs` is a committed symlink to the shared UI workspace (`libs/maia-ui-workspace/projects`). It must stay a
symlink with `preserveSymlinks` on, otherwise two copies of Angular are bundled and pages from shared libraries fail
with NG0203.

## Development

Start the backend (port 3300), then `npx ng serve`; `/api`, `/csrf` and `/logout` are proxied to it.

Everything under `src/generated` is written by the Maia generator (`:apps:amy:ui:maiaGeneration`) and is never edited
by hand.
