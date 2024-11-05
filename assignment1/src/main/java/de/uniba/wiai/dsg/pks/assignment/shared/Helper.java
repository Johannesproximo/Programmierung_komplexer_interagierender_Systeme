package de.uniba.wiai.dsg.pks.assignment.shared;

import java.util.List;

public class Helper {





    public int[] buchstabierenListe(List<String> strings){
        int[] buchstaben=new int[26];
        for (String string: strings){
            int[] get=buchstabieren(string);
            for (int i=0; i<26; i++){
                buchstaben[i]=buchstaben[i]+get[i];
            }
        }

        return  buchstaben;
    }

    public int[] buchstabieren (String s){
        int[] buchstaben=new int[26];
        for (char c : s.toLowerCase().toCharArray() ){
            switch (c){
                case 'a':
                    buchstaben[0]++;
                    break;
                case 'b':
                    buchstaben[1]++;
                    break;
                case 'c':
                    buchstaben[2]++;
                    break;
                case 'd':
                    buchstaben[3]++;
                    break;
                case 'e':
                    buchstaben[4]++;
                    break;
                case 'f':
                    buchstaben[5]++;
                    break;
                case 'g':
                    buchstaben[6]++;
                    break;
                case 'h':
                    buchstaben[7]++;
                    break;
                case 'i':
                    buchstaben[8]++;
                    break;
                case 'j':
                    buchstaben[9]++;
                    break;
                case 'k':
                    buchstaben[10]++;
                    break;
                case 'l':
                    buchstaben[11]++;
                    break;
                case 'm':
                    buchstaben[12]++;
                    break;
                case 'n':
                    buchstaben[13]++;
                    break;
                case 'o':
                    buchstaben[14]++;
                    break;
                case 'p':
                    buchstaben[15]++;
                    break;
                case 'q':
                    buchstaben[16]++;
                    break;
                case 'r':
                    buchstaben[17]++;
                    break;
                case 's':
                    buchstaben[18]++;
                    break;
                case 't':
                    buchstaben[19]++;
                    break;
                case 'u':
                    buchstaben[20]++;
                    break;
                case 'v':
                    buchstaben[21]++;
                    break;
                case 'w':
                    buchstaben[22]++;
                    break;
                case 'x':
                    buchstaben[23]++;
                    break;
                case 'y':
                    buchstaben[24]++;
                    break;
                case 'z':
                    buchstaben[25]++;
                    break;

            }
        }
        return buchstaben;
    }




}
