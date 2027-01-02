const backendHost = '127.0.0.1';
const backendPort = 8080;

/**
 * @type {import('vite').CommonServerOptions['proxy']}
 */
export default {
  // The paths of the server and the ones below them, not a page starting with one of their names, like /api-key.
  '^/(api|management|v3/api-docs(?:\\.yaml)?|oauth2|login)(?:[/?]|$)': {
    target: `http://${backendHost}:${backendPort}`,
    xfwd: true,
  },
};
