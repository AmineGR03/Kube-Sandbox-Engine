{{- define "sandbox.host" -}}
{{ .Release.Name }}.{{ .Values.baseDomain }}
{{- end }}

{{/* Labels that identify one component. Call with (dict "root" $ "component" "web"). */}}
{{- define "sandbox.selector" -}}
app.kubernetes.io/instance: {{ .root.Release.Name }}
app.kubernetes.io/component: {{ .component }}
{{- end }}

{{- define "sandbox.labels" -}}
{{ include "sandbox.selector" . }}
app.kubernetes.io/part-of: kube-sandbox
app.kubernetes.io/managed-by: {{ .root.Release.Service }}
{{- end }}

{{/* Settings the "restricted" Pod Security level asks of every container. */}}
{{- define "sandbox.containerSecurity" -}}
allowPrivilegeEscalation: false
readOnlyRootFilesystem: true
capabilities:
  drop: ["ALL"]
{{- end }}
