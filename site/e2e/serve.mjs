// Serves the built site the way a static host does: unknown URLs get 404/index.html.
import { readFile } from 'node:fs/promises';
import { createServer } from 'node:http';
import { extname } from 'node:path';

const root = new URL('../dist/spring-lab/browser', import.meta.url).pathname;
const types = {
  '.css': 'text/css',
  '.html': 'text/html; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.js': 'text/javascript',
};

createServer(async (request, response) => {
  // Parsing as a URL resolves ".." segments, so the path cannot leave the root.
  const { pathname } = new URL(request.url, 'http://localhost');
  let file = extname(pathname) ? pathname : `${pathname.replace(/\/$/, '')}/index.html`;
  let status = 200;
  let body = await readFile(root + file).catch(() => null);
  if (body === null) {
    file = '/404/index.html';
    status = 404;
    body = await readFile(root + file);
  }
  response.writeHead(status, {
    'content-type': types[extname(file)] ?? 'application/octet-stream',
  });
  response.end(body);
}).listen(Number(process.argv[2]));
