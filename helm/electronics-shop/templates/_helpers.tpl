{{/*
Reusable snippets ("named templates"). Files starting with "_" produce no Kubernetes object.
Call: {{ include "shop.labels" (dict "name" "auth" "root" $) }}
*/}}

{{/*
Labels on every object. "app" is kept from the first manifests: Deployment selectors use it, and a
selector can't be changed after creation. The app.kubernetes.io/* labels are the standard recommended ones.
*/}}
{{- define "shop.labels" -}}
{{ include "shop.podLabels" . }}
app.kubernetes.io/part-of: electronics-shop
app.kubernetes.io/managed-by: {{ .root.Release.Service }}
helm.sh/chart: {{ printf "%s-%s" .root.Chart.Name .root.Chart.Version }}
{{- end }}

{{/*
Labels on pods: only stable ones. The chart version is left out on purpose: a new chart version would
otherwise change every pod template and restart every pod.
*/}}
{{- define "shop.podLabels" -}}
app: {{ .name }}
app.kubernetes.io/name: {{ .name }}
app.kubernetes.io/instance: {{ .root.Release.Name }}
{{- end }}
