// Public values only. Never put secrets or AWS keys in frontend code.
export const config = {
  apiBase: "http://localhost:8080",
  authMode: "local",              // "local" or "cognito"
  cognitoDomain: "",              // https://<prefix>.auth.<region>.amazoncognito.com
  cognitoClientId: ""
};
