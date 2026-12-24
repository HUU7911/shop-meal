
import {
    useEffect,
    useRef
} from 'react';

import { getChatSocket } from '../socket/chatSocket';

export function useChatSocket<T = void>(
    event: string,
    handler: (data: T) => void
) {

    const handlerRef = useRef(handler);

    handlerRef.current = handler;

    useEffect(() => {

        let active = true;

        let socketInstance:
            Awaited<ReturnType<typeof getChatSocket>> | null = null;

        const listen = (data: T) => {
            handlerRef.current(data);
        };

        getChatSocket()
            .then(socket => {

                if (!active) return;

                socketInstance = socket;

                socket.on(event, listen);

            })
            .catch(error => {

                console.error(
                    `Cannot register chat event ${event}:`,
                    error
                );
            });

        return () => {

            active = false;

            socketInstance?.off(event, listen);
        };

    }, [event]);
}
