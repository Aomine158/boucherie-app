// Production : adapter apiUrl si l'API n'est pas servie sur le meme domaine
// (ex. 'http://localhost:8083/api' - dans ce cas activer le CORS cote Spring).
export const environment = {
  apiUrl: '/api'
};
