// Production build (Docker image): the API is on the SAME origin as the page, under /api.
// The nginx of this image forwards /api/... to the gateway (see nginx.conf), so the same image works
// with Docker Compose (localhost:4200), on Kubernetes behind the Ingress (localhost:8000), or on any
// domain, with no rebuild and no CORS. `ng serve` uses environment.ts instead (gateway on localhost:8888).
export const environment = {
  production: true,
  apiUrl: '/api'
};
